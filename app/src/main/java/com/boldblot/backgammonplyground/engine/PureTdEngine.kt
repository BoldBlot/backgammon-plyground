package com.boldblot.backgammonplyground.engine

import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.CubeEval
import com.boldblot.backgammonplyground.core.CubeView
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.GameSearch
import com.boldblot.backgammonplyground.core.MatchCube
import com.boldblot.backgammonplyground.core.MatchEquityTable
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.cubeLife
import com.boldblot.backgammonplyground.core.invertProbs
import com.boldblot.backgammonplyground.core.moneyJanowski

/**
 * [AnalysisEngine] on PureTD's networks ([PureTdNative]). Depth `plies` is a [Depth] code: XG plies
 * 1-4 and, for checker play, the root filter (moves within a 1-ply equity window of the best go to
 * the full depth). Money cube decisions come from the cube-aware search with PureTD's cubeful
 * network; match cube decisions from the cube-aware match search ([MatchCubeSearch]: our match
 * Janowski and the Kazaross XG2 match equity table at its leaves), or that Janowski alone at 1-ply. The checker search, levels and luck are [SearchEngine]'s.
 */
class PureTdEngine(
    private val handle: Long,
    private val met: MatchEquityTable = MatchEquityTable.DEFAULT,
    /** What an analysis records as its engine: "PureTD" for the wide net, "PureTD 4L" for the compact one. */
    private val netName: String = com.boldblot.backgammonplyground.core.EngineKind.PURETD.label,
) : SearchEngine() {
    /**
     * In matches, each side picks its moves inside the search by its match-winning chance (true), or by money
     * equity as up to 0.8.8 (false: for benchmarks only).
     */
    internal var matchAwareSearch: Boolean = true

    override val name: String get() = netName

    /** Worker threads for the played-out games ([GameSearch]), and what each does first (its priority); set by [EngineService]. */
    @Volatile var gameThreads: Int = Runtime.getRuntime().availableProcessors()
    @Volatile var workerInit: (() -> Unit)? = null

    private val games by lazy { GamesSearch(handle) }

    /** T-Roller's games on the GPU (experimental): set by EngineService when the GPU check passed and the user turned it on. */
    @Volatile internal var gpu: GpuGames? = null
    /** Called (once) when the GPU path fails: the engine goes back to the CPU for good, and the reason goes to the log. */
    @Volatile internal var onGpuFailure: ((String) -> Unit)? = null
    internal val nativeHandle: Long get() = handle

    private fun gpuFailed(why: String) {
        gpu = null
        com.boldblot.backgammonplyground.AppLog.error("GPU games failed, back to the CPU: $why")
        onGpuFailure?.invoke(why)
    }

    /** [block] on the GPU path; null when it is off, stopped (see [monitor]) or failed (then it is turned off). */
    private fun <T> onGpu(what: String, block: (GpuGames) -> T?): T? {
        val g = gpu ?: return null
        val t0 = System.nanoTime()
        val r = try { block(g) } catch (e: Throwable) { gpuFailed("$what: $e"); return null }
        if (r == null && monitor?.stop != true) { gpuFailed("$what: no values from the GPU"); return null }
        if (r != null) com.boldblot.backgammonplyground.AppLog.i("GPU games: $what in ${(System.nanoTime() - t0) / 1_000_000} ms (${g.takeStats()})")
        return r
    }

    override fun requestStop() = PureTdNative.nativeSetStop(handle, true)
    override fun clearStop() = PureTdNative.nativeSetStop(handle, false)

    override fun playsGames(ctx: CubeContext): Boolean = ctx.matchLength > 0 && matchAwareSearch

    /** The cube for [player] as the games count it: 0 centred, 1 its own, 2 the opponent's. */
    internal fun cubeOwner(ctx: CubeContext, player: Int) = when (view(ctx, player)) { CubeView.CENTRED -> 0; CubeView.MINE -> 1; CubeView.THEIRS -> 2 }

    override fun gameValues(ctx: CubeContext, posts: List<Board>, search: GameSearch): Pair<List<Float>, Int>? {
        val me = ctx.onRoll
        if (search.d && gpuForGames() != null) {
            val states = posts.map { state(it, me, 1) }
            val (a, b) = away(ctx, me) to away(ctx, Player.other(me))
            val firsts = games.postFirsts(states, a, b, ctx.crawford, cubeOwner(ctx, me), ctx.cube.value, gameThreads)
            onGpu("${search.label}, ${posts.size} plays") { it.posts(states, a, b, ctx.crawford, cubeOwner(ctx, me), ctx.cube.value, search.games, search.turns, firsts, monitor) }
                ?.let { r -> return r.first.map { it.toFloat() } to r.second }
            if (monitor?.stop == true) return null
        }
        val r = games.posts(
            posts.map { state(it, me, 1) }, away(ctx, me), away(ctx, Player.other(me)), ctx.crawford, cubeOwner(ctx, me), ctx.cube.value,
            search.games, search.turns, gameThreads, monitor, workerInit, search.d,
        ) ?: return null
        return r.first.map { it.toFloat() } to r.second
    }

    /**
     * No double ([nd]) when the double is free: with the opponent within the cube of the match a loss costs
     * [ctx].onRoll the match at this cube already, so doubling is never worse than waiting, and a little better
     * (the game may end, or the market go, before the next turn). A search values waiting as doubling a turn
     * later, level with Double/take ([dt]), and its noise can put it above; this keeps it [FREE_DOUBLE_EDGE] below.
     */
    private fun freeDoubleCap(ctx: CubeContext, nd: Double, dt: Double): Double =
        if (ctx.matchLength > 0 && !ctx.crawford && away(ctx, Player.other(ctx.onRoll)) <= ctx.cube.value) minOf(nd, dt - FREE_DOUBLE_EDGE) else nd

    override fun gamesCube(board: Board, ctx: CubeContext, search: GameSearch, base: CubeEval): Pair<CubeEval, Boolean>? {
        if (!base.cubeAvailable) return null
        val margin = minOf(kotlin.math.abs(base.afterDouble - base.noDouble), kotlin.math.abs(base.doubleTake - base.doublePass))
        if (margin > GameSearch.CUBE_CLEAR) return null
        // Background, gate only: the 3-ply check stands; the games are played on a tap in the review.
        if (gatesOnly && GameSearch.isTRoller(search)) return null
        val me = ctx.onRoll
        val gpuR = if (search.d && gpuForGames() != null) {
            val s0 = state(board, me, 0)
            val (a, b) = away(ctx, me) to away(ctx, Player.other(me))
            val firsts = games.cubeFirsts(s0, a, b, ctx.crawford, cubeOwner(ctx, me), ctx.cube.value, gameThreads)
            onGpu("${search.label}, cube${if (fastTRoller) ", fast" else ""}") { it.cube(s0, a, b, ctx.crawford, cubeOwner(ctx, me), ctx.cube.value, search.games, search.turns, firsts, monitor, fastTRoller) }
        } else null
        if (gpuR == null && monitor?.stop == true && search.d && gpuForGames() != null) return null
        val r = gpuR ?: games.cube(
            state(board, me, 0), away(ctx, me), away(ctx, Player.other(me)), ctx.crawford, cubeOwner(ctx, me), ctx.cube.value,
            search.games, search.turns, gameThreads, monitor, workerInit, search.d,
        ) ?: return null
        if (r.fast) com.boldblot.backgammonplyground.AppLog.i("Fast T-Roller cube: ${r.played} of ${r.games} games${if (r.early) " (stopped, the decision was clear)" else ""}, ${if (gpuR != null) "GPU" else "CPU"}")
        // Fast T-Roller stopping early on a clear decision is a complete answer, not a stopped search.
        return evalOf(freeDoubleCap(ctx, r.nd, r.dt), r.dt, base.doublePass.toDouble(), true, base.probs).copy(spread = r.spread.toFloat(), fast = r.fast) to (r.played == r.games || r.early)
    }


    /**
     * Money checker plays (a setting, on by default; off here for tests) scored with the cubeful network. Each
     * position after a play is the opponent's turn, valued by the cube-aware money search (the
     * money cube decisions' search, cubeful network at its leaves) as deep as the prob5 search
     * would look; the mover's equity is minus the opponent's best (double or not).
     */
    @Volatile var cubefulCheckers: Boolean = false

    /**
     * Match checker plays deeper than 1-ply scored by the cube-aware match search ([MatchCubeSearch]): each
     * position after a play is the opponent's turn, with cube decisions at every node and the match Janowski
     * at the leaves under the cube state there. Off (as up to 0.9.0, for benchmarks only): the cubeless
     * probabilities are averaged through the tree and the match Janowski is applied once, to the position
     * after the play.
     */
    @Volatile var cubeAwareMatchCheckers: Boolean = true

    /**
     * Fast T-Roller (Settings; approximate): the cube games stop early when the decision is clear and the luck term comes from the compact net
     * ([GamesSearch.fast]). [setFast] sets it with the compact net's handle (0: none, or the compact net is this engine's own).
     */
    @Volatile var fastTRoller: Boolean = false
        private set
    fun setFast(on: Boolean, luckHandle: Long) { fastTRoller = on; games.fast = on; games.luckHandle = if (on) luckHandle else 0L }

    /**
     * Fast search (Settings; approximate): inside the 2-, 3- and 4-ply searches a small network picks the 8 most promising plays of each roll
     * for the full network. [setSmallNet] switches it, with the network file's path; false when
     * the file cannot be loaded (it stays off). With it on, T-Roller's games use it too, with the fused multiply-add, on the processor: the
     * GPU games are not used then ([gpuForGames]).
     */
    @Volatile var smallNet: Boolean = false
        private set
    override val prefilter get() = smallNet
    /** The GPU games, unless the fast search is on (its games run on the processor); the skip is logged once per change of the setting. */
    private fun gpuForGames(): GpuGames? {
        val g = gpu ?: return null
        if (!smallNet) return g
        if (!gpuSkipLogged) { gpuSkipLogged = true; com.boldblot.backgammonplyground.AppLog.i("T-Roller games on the processor: the GPU is not used while fast search is on (${name})") }
        return null
    }
    private var gpuSkipLogged = false

    fun setSmallNet(path: String?): Boolean {
        val ok = PureTdNative.nativeSetSmallNet(handle, path)
        smallNet = ok && path != null
        games.setSmallNet(if (smallNet) path else null)
        gpuSkipLogged = false
        return ok
    }

    override val rankingMode: Any? get() = listOf(cubefulCheckers, matchAwareSearch, cubeAwareMatchCheckers, fastTRoller, smallNet)

    // ---- positions ------------------------------------------------------------------------------

    /** Engine position with [white] as WHITE; [turn] 0 = WHITE to act next, 1 = the other side. */
    internal fun state(board: Board, white: Int, turn: Int, out: IntArray = IntArray(29), at: Int = 0): IntArray {
        val black = Player.other(white)
        for (i in 0 until 24) {
            val m = board.count(white, i)
            out[at + i] = if (m > 0) m else -board.count(black, 23 - i)
        }
        out[at + 24] = board.bar(white); out[at + 25] = board.bar(black)
        out[at + 26] = board.off(white); out[at + 27] = board.off(black)
        out[at + 28] = turn
        return out
    }

    /** Probabilities for [mover] of positions right after its move (the opponent to roll). */
    private fun postProbs(mover: Int, boards: List<Board>, plies: Int, weights: FloatArray?): List<List<Float>> {
        if (boards.isEmpty()) return emptyList()
        val s = IntArray(29 * boards.size)
        boards.forEachIndexed { k, b -> state(b, mover, 1, s, 29 * k) }
        val r = PureTdNative.nativePostProbs(handle, s, plies, weights) ?: error("PureTD evaluation failed")
        return List(boards.size) { k -> List(5) { r[5 * k + it] } }
    }

    /** Pre-roll probabilities for the player on roll. */
    private fun preProbs(board: Board, onRoll: Int, plies: Int, weights: FloatArray?): List<Float> {
        val r = PureTdNative.nativePostProbs(handle, state(board, onRoll, 0), plies, weights) ?: error("PureTD evaluation failed")
        return invertProbs(List(5) { r[it] })
    }

    private fun view(ctx: CubeContext, player: Int): CubeView = when {
        ctx.cube.centred -> CubeView.CENTRED
        ctx.cube.owner == player -> CubeView.MINE
        else -> CubeView.THEIRS
    }

    internal fun away(ctx: CubeContext, player: Int) = ctx.matchLength - ctx.score[player]

    /**
     * Weights of a side's 5 probabilities (win, gammon, backgammon, lose gammon, lose backgammon) in its
     * match-winning chance, for [white] then the other side: what each side maximizes when it picks its
     * move inside the search. Null for money games (the search then uses money equity).
     */
    internal fun matchWeights(ctx: CubeContext, white: Int): FloatArray? {
        if (ctx.matchLength == 0 || !matchAwareSearch) return null
        val v = ctx.cube.value
        fun side(me: Int): List<Float> {
            val a = away(ctx, me); val b = away(ctx, Player.other(me))
            fun after(won: Int, lost: Int) = met.after(a, b, ctx.crawford, won, lost)
            val l1 = after(0, v); val lg = after(0, 2 * v); val lb = after(0, 3 * v)
            val w1 = after(v, 0); val wg = after(2 * v, 0); val wb = after(3 * v, 0)
            return listOf(w1 - l1, wg - w1, wb - wg, lg - l1, lb - lg).map { it.toFloat() }
        }
        return (side(white) + side(Player.other(white))).toFloatArray()
    }

    /** Cubeful equity (normalized, EMG in matches) for the mover of [post], from its probabilities. */
    private fun postEquity(post: Board, ctx: CubeContext, p: List<Float>): Float {
        val mover = ctx.onRoll
        val opp = Player.other(mover)
        val v = ctx.cube.value
        val finished = post.off(mover) == 15
        if (ctx.matchLength == 0) {
            if (finished) return if (ctx.jacoby && ctx.cube.centred) 1f else 1 + p[1] + p[2]
            return (-moneyJanowski(invertProbs(p), cubeLife(post), view(ctx, opp), ctx.jacoby && ctx.cube.centred)).toFloat()
        }
        val mine = MatchCube(met, p, away(ctx, mover), away(ctx, opp), ctx.crawford, cubeLife(post))
        if (finished) {
            val pts = (1 + p[1] + p[2]).toInt()
            return mine.toEmg(met.after(away(ctx, mover), away(ctx, opp), ctx.crawford, pts * v, 0), v).toFloat()
        }
        val theirs = MatchCube(met, invertProbs(p), away(ctx, opp), away(ctx, mover), ctx.crawford, cubeLife(post))
        return mine.toEmg(1 - theirs.cubeful(view(ctx, opp), v), v).toFloat()
    }

    // ---- checker play ---------------------------------------------------------------------------

    /**
     * Both sides bearing off with a checker off each: PureTD's bear-off table gives exact winning chances at 1-ply (no
     * gammons left), so the best play is found there. Not with the cubeful network (money cubeful checker play).
     */
    override fun exactAtOnePly(ctx: CubeContext, posts: List<Board>): Boolean =
        !(cubefulCheckers && ctx.matchLength == 0) && hasBearoff &&
            posts.all { b -> (0..1).all { p -> b.allHome(p) && b.off(p) > 0 } }

    private val hasBearoff: Boolean by lazy { PureTdNative.nativeHasBearoff(handle) }

    override fun evaluate(board: Board, ctx: CubeContext, posts: List<Board>, plies: Int): List<PostEval> {
        if (cubefulCheckers && ctx.matchLength == 0) return posts.map { cubefulPost(it, ctx, plies) }
        if (cubeAwareMatchCheckers && ctx.matchLength > 0 && matchAwareSearch && plies >= 2) return posts.map { matchPost(it, ctx, plies) }
        val probs = postProbs(ctx.onRoll, posts, plies, matchWeights(ctx, ctx.onRoll))
        return posts.indices.map { PostEval(postEquity(posts[it], ctx, probs[it]), probs[it]) }
    }

    /** [post] (after [ctx].onRoll's play) valued for the mover by the opponent's cube-aware match search, [plies] - 1 rolls deep. */
    private fun matchPost(post: Board, ctx: CubeContext, plies: Int): PostEval {
        val mover = ctx.onRoll
        val opp = Player.other(mover)
        if (post.off(mover) == 15) {
            val probs = postProbs(mover, listOf(post), 1, null)[0]
            return PostEval(postEquity(post, ctx, probs), probs)
        }
        val levels = plies - 1
        val tree = (if (levels == 3 && selectiveL3 in 1..99)
            PureTdNative.nativeCubeTreeSelective(handle, state(post, opp, 0), levels, matchWeights(ctx, opp), 1, selectiveL3)
        else
            PureTdNative.nativeCubeTree(handle, state(post, opp, 0), levels, matchWeights(ctx, opp))) ?: error("PureTD cube search failed")
        val search = MatchCubeSearch(met, tree, levels, away(ctx, opp), away(ctx, mover), ctx.crawford)
        val probs = invertProbs(search.probs())
        val mine = MatchCube(met, probs, away(ctx, mover), away(ctx, opp), ctx.crawford, cubeLife(post))
        return PostEval(mine.toEmg(1 - search.rootValue(view(ctx, opp), ctx.cube.value), ctx.cube.value).toFloat(), probs)
    }

    /** [post] (after [ctx].onRoll's play) valued for the mover by the opponent's cube-aware money search. */
    private fun cubefulPost(post: Board, ctx: CubeContext, plies: Int): PostEval {
        val mover = ctx.onRoll
        val opp = Player.other(mover)
        if (post.off(mover) == 15) {
            val probs = postProbs(mover, listOf(post), 1, null)[0]
            return PostEval(postEquity(post, ctx, probs), probs)
        }
        val owner = view(ctx, opp)
        val r = PureTdNative.nativeCube(handle, state(post, opp, 0), plies, owner.ordinal, ctx.jacoby && ctx.cube.centred)
            ?: error("PureTD cube evaluation failed")
        val nd = r[0]
        val dt = r[1]
        val theirs = if (owner != CubeView.THEIRS) maxOf(nd, minOf(dt, 1f)) else nd
        return PostEval(-theirs, invertProbs(List(5) { r[2 + it] }))
    }

    // ---- cube -----------------------------------------------------------------------------------

    override fun computeCube(board: Board, ctx: CubeContext, plies: Int): CubeEval {
        val me = ctx.onRoll
        val v = ctx.cube.value
        val owner = view(ctx, me)
        val depth = Depth.of(plies).plies
        val nd: Double
        val dt: Double
        val dp: Double
        val probs: List<Float>
        val available: Boolean
        if (ctx.matchLength == 0) {
            val r = PureTdNative.nativeCube(handle, state(board, me, 0), depth, owner.ordinal, ctx.jacoby && ctx.cube.centred)
                ?: error("PureTD cube evaluation failed")
            nd = r[0].toDouble(); dt = r[1].toDouble(); dp = 1.0
            probs = List(5) { r[2 + it] }
            available = owner != CubeView.THEIRS
        } else {
            // Deeper than 1-ply: the cube-aware search, with cube decisions at every node of the tree.
            val b30 = leafLife && depth == 3
            val search = if (depth >= 2) matchSearch(board, ctx, depth, b30) else null
            probs = search?.first?.probs() ?: preProbs(board, me, depth, matchWeights(ctx, me))
            val mc = MatchCube(met, probs, away(ctx, me), away(ctx, Player.other(me)), ctx.crawford, cubeLife(board))
            val plain = search?.first?.root(owner, v) ?: mc.decision(owner, v)
            // 30B: double / no double by the leaf cube lives, take / pass by the plain values. No double is moved so that its
            // distance to min(DT, DP) is 30B's, while DT and DP stay plain.
            val (a, b, c) = search?.second?.root(owner, v)?.let { bb ->
                Triple(bb.first + (minOf(plain.second, plain.third) - minOf(bb.second, bb.third)), plain.second, plain.third)
            } ?: plain
            dt = mc.toEmg(b, v); dp = mc.toEmg(c, v)
            available = mc.canDoubleNow(owner, v)
            nd = mc.toEmg(a, v).let { if (available) freeDoubleCap(ctx, it, dt) else it }
        }
        return evalOf(nd, dt, dp, available, probs)
    }

    /**
     * The match cube search for the player on roll, [depth] XG plies (depth - 1 rolls deep); with [b30] also the same tree with
     * the 30B leaf cube lives ([leafLives]).
     */
    private fun matchSearch(board: Board, ctx: CubeContext, depth: Int, b30: Boolean = false): Pair<MatchCubeSearch, MatchCubeSearch?> {
        val me = ctx.onRoll
        val levels = depth - 1
        val root = state(board, me, 0)
        val w = matchWeights(ctx, me)
        val n = MatchCubeSearch.pow21(levels).toInt()
        val states = if (b30) IntArray(29 * n) else null
        val tree = (if (states != null) PureTdNative.nativeCubeTreeStates(handle, root, levels, w, states)
        else if (levels == 3 && selectiveL3 in 1..99) PureTdNative.nativeCubeTreeSelective(handle, root, levels, w, 1, selectiveL3)
        else PureTdNative.nativeCubeTree(handle, root, levels, w))
            ?: error("PureTD cube search failed")
        val plain = MatchCubeSearch(met, tree, levels, away(ctx, me), away(ctx, Player.other(me)), ctx.crawford)
        val b = states?.let { MatchCubeSearch(met, tree, levels, away(ctx, me), away(ctx, Player.other(me)), ctx.crawford, leafLives(tree, levels, it)) }
        return plain to b
    }

    /**
     * 30B (adopted 2026-11-25 for the 3-ply match cube): per live contact leaf of the tree, the cube life of each cube state
     * (centred, mine, theirs) of the side on roll there, x = clamp(0.68 + 0.6 (implied - 0.68), 0.6, 0.9), the implied life from
     * the money cubeful network at the leaf, (E - dead) / (live - dead) by money Janowski (Jacoby off); 0.68 where live and dead
     * are within 0.05. Races keep the pip rule (null).
     */
    private fun leafLives(tree: FloatArray, levels: Int, states: IntArray): Array<DoubleArray?> {
        val n = MatchCubeSearch.pow21(levels).toInt()
        var start = 0L; var k = 1L
        repeat(levels) { k *= 21; start += k }
        val leafStart = start.toInt()
        val views = arrayOf(CubeView.CENTRED, CubeView.MINE, CubeView.THEIRS)
        // One batched call for every live contact leaf (the three cube states of each in one pass).
        val live = (0 until n).filter { i ->
            val st0 = 29 * i
            tree[leafStart + 7 * i + 5] == 0f && !(states[st0 + 26] == 0 && states[st0 + 27] == 0 && (0 until 26).all { states[st0 + it] == 0 })
        }
        val packed = IntArray(29 * live.size)
        live.forEachIndexed { j, i -> states.copyInto(packed, 29 * j, 29 * i, 29 * i + 29) }
        val vals = if (live.isEmpty()) FloatArray(0) else PureTdNative.nativeCubefulViews(handle, packed) ?: return Array(n) { null }
        val at = IntArray(n) { -1 }
        live.forEachIndexed { j, i -> at[i] = j }
        return Array(n) { i ->
            val j = at[i]
            if (j < 0) return@Array null
            val o = leafStart + 7 * i
            val q = List(5) { tree[o + it] }
            val e = doubleArrayOf(vals[3 * j].toDouble(), vals[3 * j + 1].toDouble(), vals[3 * j + 2].toDouble())
            DoubleArray(3) { s ->
                val dead = moneyJanowski(q, 0.0, views[s], false)
                val d = moneyJanowski(q, 1.0, views[s], false) - dead
                if (kotlin.math.abs(d) <= 0.05) 0.68 else (0.68 + B30_BETA * ((e[s] - dead) / d - 0.68)).coerceIn(B30_LO, B30_HI)
            }
        }
    }

    /** PureTD's own move generator, as resulting boards (used to cross-check the Kotlin one in tests). */
    fun legalBoards(board: Board, player: Int, d1: Int, d2: Int): Set<Board> {
        val r = PureTdNative.nativeLegalStates(state(board, player, 0), d1, d2) ?: return emptySet()
        return List(r.size / 29) { k ->
            val o = 29 * k
            val me = IntArray(25)
            val them = IntArray(25)
            for (i in 0 until 24) {
                val v = r[o + i]
                if (v > 0) me[i] = v else if (v < 0) them[23 - i] = -v
            }
            me[24] = r[o + 24]; them[24] = r[o + 25]
            if (player == Player.HUMAN) Board.fromSides(me, them) else Board.fromSides(them, me)
        }.toSet()
    }

    companion object {
        /** 30B's rule: x = clamp(0.68 + beta (implied - 0.68), lo, hi). */
        const val B30_BETA = 0.6
        const val B30_LO = 0.6
        const val B30_HI = 0.9
        /** How far (normalized equity) No double is kept below Double/take when the double is free. */
        const val FREE_DOUBLE_EDGE = 0.001
    }
}
