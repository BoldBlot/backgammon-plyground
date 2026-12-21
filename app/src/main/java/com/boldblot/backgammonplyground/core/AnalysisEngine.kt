package com.boldblot.backgammonplyground.core

import kotlinx.serialization.Serializable

/** Computer strengths (depth and noise: see engine/PureTdEngine). */
enum class CpuLevel(val engineLevel: Int, val label: String, val description: String) {
    BEGINNER(0, "Beginner", "1-ply, heavy noise"),
    CASUAL(1, "Casual", "1-ply, noise"),
    INTERMEDIATE(2, "Intermediate", "1-ply, light noise"),
    ADVANCED(3, "Advanced", "1-ply, slight noise"),
    EXPERT(4, "Expert", "1-ply, no noise"),
    WORLD_CLASS(5, "World Class", "3-ply, moves within 0.04"),
    SUPREMO(6, "Supremo", "3-ply, moves within 0.08"),
    GRANDMASTER(7, "Grandmaster", "3-ply, moves within 0.16"),
    /** PR <2: 2-ply on every legal move, cube 2-ply (faster than [MAXIMUM]). */
    STRONG(10, "Strong", "2-ply, every legal move"),
    /** PR <1: 3-ply on every legal move, cube 3-ply. */
    MAXIMUM(8, "Maximum", "3-ply, every legal move"),

    /**
     * Match play with PureTD: T-Roller 48 ([GameSearch.T48], cube [GameSearch.TC48]).
     * In money games, and with the other engines, it plays as [MAXIMUM].
     */
    NEW_BEST(11, "New Best (experimental)", "Matches: T-Roller 48"),

    /** Plays at Grandmaster depth but makes errors and blunders at a set rate ([MistakeRate]). */
    MISTAKES(9, "Mistake rate", "Errors and blunders at a set rate");

    companion object {
        /** Levels defined by depth and noise. */
        val classic: List<CpuLevel> get() = entries.filter { it != MISTAKES }
    }
}

/** One ranked candidate play. Equity is cubeful and normalized (EMG) for the mover. */
@Serializable
data class Candidate(
    val move: Move,
    val equity: Float,
    /** Cubeless: win, win gammon, win backgammon, lose gammon, lose backgammon. */
    val probs: List<Float>,
    val plies: Int,
    /** XG's level of a play read from an .xg file when it is one of its Rollers (1000-1002) or from its opening book (998, 999) or rolled out (100), for its icon. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER) val xgLevel: Int? = null,
)

data class RankResult(val candidates: List<Candidate>, val playedIndex: Int)

/** Cube decision equities, normalized, from the point of view of the player on roll. */
@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class CubeEval(
    val noDouble: Float,
    val doubleTake: Float,
    val doublePass: Float,
    val optimal: Float,
    val shouldDouble: Boolean,
    val shouldTake: Boolean,
    val optional: Boolean,
    val cubeAvailable: Boolean,
    val probs: List<Float>,
    /** The engine that evaluated it ("PureTD"); null in analyses saved before 0.7.11. */
    val engine: String? = null,
    /** Its depth ([Depth] code); null in analyses saved before 0.7.11. */
    val plies: Int? = null,
    /** Standard error of No double minus Double/take, when the decision came from played-out games ([GameSearch]). */
    val spread: Float? = null,
    /** An analysis read from another program's file ([XgImport]): its level as that program names it ("3-ply", "XG Roller++"). */
    val level: String? = null,
    /** Made by a search that has changed since ([markedObsolete]): analyzed again the next time the quiz shows it. */
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER) val obsolete: Boolean = false,
    /** T-Roller's games with the fast (approximate) speed-ups: stopped early when the decision was clear, the luck term from the compact net. */
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER) val fast: Boolean = false,
    /** Searched 2 plies or more with Fast search on ([AnalysisEngine.prefilter]): a small network chose the plays the deeper search looked at. */
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER) val prefilter: Boolean = false,
) {
    /** Read from a file of another program, not worked out by one of PlyGround's engines. */
    val imported: Boolean get() = level != null

    /** "PureTD 4-ply"; "Engine unknown, 4-ply" or "Engine unknown" for what older analyses recorded; ", fast (approximate)" after a fast T-Roller; ", prefilter" after Fast search; " (obsolete)" after it. */
    val label: String get() {
        if (level != null) return "${engine ?: UNKNOWN_ENGINE} $level"
        val depth = plies?.let { Depth.of(it).label(cube = true) }
        return (if (engine != null) listOfNotNull(engine, depth).joinToString(" ") else listOfNotNull(UNKNOWN_ENGINE, depth).joinToString(", ")) +
            (if (fast) FAST_LABEL else "") + (if (prefilter) PREFILTER_LABEL else "") + if (obsolete) OBSOLETE else ""
    }

    /** This evaluation marked obsolete; one read from another program's file stays as it is. */
    fun markedObsolete(): CubeEval = if (imported || obsolete) this else copy(obsolete = true)

    /** Equity after doubling, given the opponent's best response. */
    val afterDouble: Float get() = minOf(doubleTake, doublePass)
}

/** Short depth code for 3-ply on every legal move ("Maximum"); see [Depth]. */
const val MAX_PLIES = 4

/** Moves always searched deeper by a pruned checker search, whatever their 1-ply gap to the best. */
const val MIN_SEARCHED = 5

/**
 * Most moves a pruned checker search takes deeper (the best at 1-ply, plus the move played). With
 * many plays inside the window (big doubles in an endgame) every one of them at 3- or 4-ply took
 * minutes on a phone; past the 16th best at 1-ply the right play is practically never found.
 */
const val MAX_SEARCHED = 16

/**
 * A game the mover can no longer win, or no longer lose, with no gammon or backgammon still at
 * stake between the plays (1-ply chances within this of each other): every play is worth the same,
 * so the search stops at 1-ply.
 */
const val DECIDED_CHANCE = 0.0005f

/**
 * Root filter of the checker search: the [MIN_SEARCHED] best moves at 1-ply and every move within
 * [within] of the best are searched deeper, at most [MAX_SEARCHED] of them ([ALL]: every move).
 * Settings offer pruning on ([WIDE]) or off ([ALL]);
 * [NARROW] and [NORMAL] remain for the computer's levels and for analyses stored with them.
 */
enum class MoveFilter(val within: Float, val label: String) {
    NARROW(0.04f, "±0.04"),
    NORMAL(0.08f, "±0.08"),
    WIDE(0.16f, "pruned"),
    ALL(Float.POSITIVE_INFINITY, "all moves"),
    /**
     * A funnel, each deeper stage on fewer plays (2-ply: 8 within 0.08; 3-ply: 2-ply on 16 within 0.16, then 3-ply on 8 within
     * 0.08; 4-ply: then 4-ply on 3 within 0.04, what code 50 stored). Cube decisions: the shallow stages first, deeper only
     * when close. Codes 24, 34, 44.
     */
    FAST(0.16f, "fast"),
}

/**
 * Searches that end in short played-out games (match play, PureTD only; elsewhere they fall back to [plies]
 * with pruning). Named X/YY/Z: X plies first, then YY games of Z turns each. Checker play: every play at
 * 1-ply, [plies] for the 16 best within 0.16, then the games for the [plays] best within [within], all on the
 * same dice. Cube decisions: [plies] first, then the games for No double and Double/take when [plies] leaves
 * the decision closer than [CUBE_CLEAR]. [FAST4] has no games: 2-ply, 3-ply (8 plays within 0.08), then 4-ply
 * for the 3 best within 0.04. [code] is what analyses store (see [Depth]); never change one.
 */
enum class GameSearch(
    val code: Int, val label: String, val cube: Boolean, val plies: Int, val games: Int, val turns: Int, val plays: Int = 0, val within: Float = 0f,
    /** T-Roller checker play: the value is (1 - blend) x 4-ply + blend x games. */
    val blend: Float = 0f,
    /** D: in each game the first move after the root is chosen at 2-ply, not 1-ply. */
    val d: Boolean = false,
) {
    FAST4(50, "4-ply, fast", false, 4, 0, 0, 3, 0.04f),
    G36(51, "3/36/7", false, 3, 36, 7, 3, 0.04f),
    G108(52, "3/108/7", false, 3, 108, 7, 4, 0.06f),
    G144(53, "3/144/7", false, 3, 144, 7, 4, 0.06f),
    G288(54, "3/288/7", false, 3, 288, 7, 5, 0.08f),
    C44(61, "3/44/7", true, 3, 44, 7),
    C48(62, "3/48/11", true, 3, 48, 11),
    C288(63, "3/288/11", true, 3, 288, 11),

    // T-Roller (Truncated Roller, 0.9.21). Checker play: 4-ply fast, then games of 7 turns on the plays 4-ply searched within the
    // T-gate (off: top 3 within 0.04; T3: top 3 within 0.02; T2: top 2 within 0.02), half 4-ply, half games. Cube: a 3-ply check,
    // then games of 11 turns when 3-ply leaves the decision closer than CUBE_CLEAR. D always on.
    T48(70, "T-Roller 48", false, 4, 48, 7, 3, 0.04f, 0.5f, true),
    T144(71, "T-Roller 144", false, 4, 144, 7, 3, 0.04f, 0.5f, true),
    T288(72, "T-Roller 288", false, 4, 288, 7, 3, 0.04f, 0.5f, true),
    T48G3(73, "T-Roller 48, T3", false, 4, 48, 7, 3, 0.02f, 0.5f, true),
    T144G3(74, "T-Roller 144, T3", false, 4, 144, 7, 3, 0.02f, 0.5f, true),
    T288G3(75, "T-Roller 288, T3", false, 4, 288, 7, 3, 0.02f, 0.5f, true),
    T48G2(76, "T-Roller 48, T2", false, 4, 48, 7, 2, 0.02f, 0.5f, true),
    T144G2(77, "T-Roller 144, T2", false, 4, 144, 7, 2, 0.02f, 0.5f, true),
    T288G2(78, "T-Roller 288, T2", false, 4, 288, 7, 2, 0.02f, 0.5f, true),
    TC48(80, "T-Roller 48", true, 3, 48, 11, d = true),
    TC144(81, "T-Roller 144", true, 3, 144, 11, d = true),
    TC288(82, "T-Roller 288", true, 3, 288, 11, d = true);

    /** The T-Roller options offered: game counts, and the T-gates of checker play. */
    enum class TGate(val label: String, val note: String) {
        OFF("Off", "Games on the top 3 plays within 0.04"),
        T3("T3", "Games on the top 3 within 0.02"),
        T2("T2", "Games on the top 2 within 0.02"),
    }

    companion object {
        /** A cube decision [plies] settles by this much (normalized equity) is not played out. */
        const val CUBE_CLEAR = 0.06f
        val checker: List<GameSearch> get() = entries.filter { !it.cube }
        val cubes: List<GameSearch> get() = entries.filter { it.cube }
        fun of(code: Int): GameSearch? = entries.firstOrNull { it.code == code }

        /** The game counts T-Roller offers. */
        val T_GAMES = listOf(48, 144, 288)

        /** The T-Roller search for [games] games ([cube] decisions, or checker play with [gate]). */
        fun tRoller(games: Int, cube: Boolean, gate: TGate = TGate.OFF): GameSearch {
            val i = T_GAMES.indexOf(games).coerceAtLeast(0)
            return if (cube) listOf(TC48, TC144, TC288)[i] else listOf(T48, T144, T288, T48G3, T144G3, T288G3, T48G2, T144G2, T288G2)[3 * gate.ordinal + i]
        }

        /** Whether [s] is a T-Roller search, and its gate (checker play). */
        fun isTRoller(s: GameSearch) = s.code in 70..89
        fun gateOf(s: GameSearch): TGate = if (s.cube || s.code !in 70..78) TGate.OFF else TGate.entries[(s.code - 70) / 3]

        /**
         * The T-Roller search that replaces a games search of 0.9.20 and earlier in the settings (3/36/7 to 3/288/7 and
         * 3/44/7 to 3/288/11): the nearest game count. Analyses keep their old codes and labels.
         */
        fun successor(s: GameSearch): GameSearch? = when (s) {
            G36, C44, C48 -> if (s.cube) TC48 else T48
            G108, G144 -> T144
            G288 -> T288
            C288 -> TC288
            else -> null
        }
    }
}

/**
 * An analysis depth: XG plies (1 = network only, up to [MAX_SEARCH_PLIES]) and, for checker play,
 * the root [filter]; or a [search] by played-out games (then [plies] is its first stage).
 * Passed to the engine and stored with analyses as [code]: 10 × plies + filter (11-43), a
 * [GameSearch.code] (50-69), or the short codes 0 = 1-ply, 1-3 = 3-ply within 0.04 / 0.08 / 0.16 and
 * 4 = 3-ply for every legal move. 100 more marks a search the user stopped early ([incomplete]): its
 * values are those of the last stage that finished, or of the games played so far.
 *
 * Settings hand the engines one number for both kinds of game ([dual]): the engine takes the half
 * that fits the position ([resolve]) and records that.
 */
data class Depth(val plies: Int, val filter: MoveFilter = MoveFilter.ALL, val search: GameSearch? = null, val incomplete: Boolean = false) {
    val code: Int get() = (search?.code ?: (10 * plies + filter.ordinal)) + (if (incomplete) INCOMPLETE else 0)

    /** "1-ply", "3-ply, pruned", "4-ply, all moves", "3-ply ±0.04", "T-Roller 144"; [cube] leaves the filter out. */
    fun label(cube: Boolean = false): String = when {
        search != null -> search.label
        plies <= 1 -> "$plies-ply"
        filter == MoveFilter.FAST -> "$plies-ply, fast"
        cube -> "$plies-ply"
        filter == MoveFilter.ALL || filter == MoveFilter.WIDE -> "$plies-ply, ${filter.label}"
        else -> "$plies-ply ${filter.label}"
    } + (if (incomplete) ", incomplete" else "")

    /**
     * This depth as the pickers offer it: with the slow analysis modes off ([slow] false, Advanced engine settings), a
     * plain search of 2 plies or more runs fast. 1-ply and the searches by played-out games stay.
     */
    fun offered(slow: Boolean): Depth = if (slow || search != null || plies <= 1 || filter == MoveFilter.FAST) this else copy(filter = MoveFilter.FAST)

    /** The depth without its played-out games: what a money game or another engine searches instead. */
    val plain: Depth get() = when {
        search == null -> this
        search.blend > 0f -> Depth(4, MoveFilter.FAST, incomplete = incomplete)
        else -> Depth(search.plies, MoveFilter.WIDE, incomplete = incomplete)
    }

    /**
     * Whether this search is at least as thorough as [other] (for the same kind of decision): played-out games
     * beat plies; then more plies, a wider filter, more games. A search stopped early is below one that finished.
     */
    fun atLeast(other: Depth): Boolean {
        if (incomplete && !other.incomplete) return false
        val a = strength()
        val b = other.strength()
        for (i in a.indices) if (a[i] != b[i]) return a[i] > b[i]
        return true
    }

    private fun strength(): List<Float> = listOf(
        if ((search?.games ?: 0) > 0) 1f else 0f, plies.toFloat(), (if (search != null) MoveFilter.WIDE.within else filter.within).coerceAtMost(1f), (search?.games ?: 0).toFloat(),
    )

    companion object {
        const val MAX_SEARCH_PLIES = 4
        /** Added to a code when the search was stopped early. */
        const val INCOMPLETE = 100
        private const val DUAL = 1000

        /**
         * The deepest search in a pure race by default (Settings → Analysis → Races): 3-ply since 0.10.3. 4-ply runs on the CPU
         * only, so on a phone with T-Roller on the GPU it saved little (10-23 s a close race play); 3-ply picked the same plays
         * in a real match's 15 race positions at 3-15 times less.
         */
        const val RACE_DEFAULT = 3
        /** Race cube decisions keep their search at this cap and above (3-ply and 4-ply); below it they are capped too. */
        const val RACE_CUBE_KEEP = 3
        /** The race depths offered: XG plies. */
        val RACE_DEPTHS = listOf(4, 3, 2, 1)

        /**
         * The plain code [code] searches with in a pure race during a game (0.10.1): the computer's play and the game's analysis. Checker
         * play: never played-out games (4-ply ranks close race plays as well as T-Roller 48, at half the time; notes on the late-game
         * test), and at most [cap] plies. Cube decisions keep their search unless [cap] is below [RACE_CUBE_KEEP].
         */
        fun inRace(code: Int, cap: Int, cube: Boolean): Int {
            if (cube && cap >= RACE_CUBE_KEEP) return code
            val d = of(code)
            val p = if (d.search != null) d.plain.copy(incomplete = false) else d
            if (p.plies <= cap) return p.code
            return (if (cap <= 1) Depth(1) else p.copy(plies = cap)).code
        }

        fun of(code: Int): Depth = when {
            code >= DUAL -> of(code % DUAL)
            code >= INCOMPLETE -> of(code - INCOMPLETE).copy(incomplete = true)
            // Code 50 (4-ply, fast, 0.8.10 to 0.9.20) is 44 now.
            code == GameSearch.FAST4.code -> Depth(4, MoveFilter.FAST)
            code >= 50 -> GameSearch.of(code)?.let { Depth(it.plies, MoveFilter.WIDE, it) } ?: Depth(MAX_SEARCH_PLIES, MoveFilter.WIDE)
            code >= 10 -> Depth((code / 10).coerceIn(1, MAX_SEARCH_PLIES), MoveFilter.entries[(code % 10).coerceAtMost(MoveFilter.FAST.ordinal)])
                .let { if (it.plies == 1 && it.filter == MoveFilter.FAST) it.copy(filter = MoveFilter.ALL) else it }
            code <= 0 -> Depth(1)
            code >= MAX_PLIES -> Depth(3, MoveFilter.ALL)
            else -> Depth(3, MoveFilter.entries[code - 1])
        }

        /** One number for [money] games and [match] play (both plain codes). */
        fun dual(money: Int, match: Int): Int = if (money == match) money else money + DUAL * (match + 1)

        /** The plain code of [code] for a match ([match]) or a money game; plain codes come back as they are. */
        fun resolve(code: Int, match: Boolean): Int = if (code < DUAL) code else if (match) code / DUAL - 1 else code % DUAL
    }
}

/**
 * What a running search tells the screen, and how the screen stops it. The engine reports from its own
 * thread; [requestStop] may come from any thread. A stopped search returns what it has ([Depth.incomplete]).
 */
class SearchMonitor {
    @Volatile var stop: Boolean = false
        private set
    /** What is being worked on ("3-ply on 16 plays", "Games"), with [done] of [total] steps (0 of 0: not counted). */
    @Volatile var what: String = ""
        private set
    @Volatile var done: Int = 0
        private set
    @Volatile var total: Int = 0
        private set
    /** Set by the engine: makes its native search return at once. */
    @Volatile var onStop: (() -> Unit)? = null

    fun report(what: String, done: Int, total: Int) { this.what = what; this.done = done; this.total = total }
    fun requestStop() { stop = true; onStop?.invoke() }
}

/** What an analysis label says when the engine was not recorded (analyses made before 0.7.11). */
const val UNKNOWN_ENGINE = "Engine unknown"

/** Label of a stored analysis depth code (see [Depth]). */
/**
 * The version of the searches. Raise it whenever a change makes an existing search give other results: at the next
 * start the app marks every analysis in My positions, New errors and New Marked obsolete (once).
 */
const val SEARCH_VERSION = 2

/** After the label of an obsolete analysis. */
const val OBSOLETE = " (obsolete)"

/** After the label of a cube decision made with fast T-Roller's approximations (Advanced engine settings). */
const val FAST_LABEL = ", fast (approximate)"

/** After the label of an analysis of 2 plies or more made with Fast search on (a small network prefilters the plays). */
const val PREFILTER_LABEL = ", prefilter"

fun plyLabel(plies: Int): String = Depth.of(plies).label()

/**
 * Engines the app plays and analyzes with. Since 0.10.0 only PureTD: GNU BG and Open Sage stay as names, so that
 * stored settings, matches and analyses that name them still load and old matches keep their opponent's name, but
 * a choice of either plays and analyzes with PureTD ([current]). Never rename the values: they are stored.
 */
enum class EngineKind(val label: String) {
    PURETD("PureTD"), GNUBG("GNU BG"), SAGE("Open Sage");

    /** An engine no longer in the app (its stored choices use PureTD). */
    val retired: Boolean get() = this != PURETD

    /** The engine that plays and analyzes for this choice. */
    val current: EngineKind get() = if (retired) PURETD else this

    companion object {
        /** The engines the app has: the ones offered in pickers. */
        val available: List<EngineKind> = entries.filterNot { it.retired }
    }
}

/**
 * PureTD's two network sizes (Advanced engine settings). [engineName] is what an analysis records:
 * the wide net keeps the plain "PureTD" every earlier analysis carries.
 */
enum class PureTdNet(val label: String, val cubeless: String, val cubeful: String, val engineName: String, val note: String) {
    WIDE("Wide 5L", "prob5_wide.ptw", "cubeful_wide.ptw", "PureTD", "Five hidden layers (768, 768, 256, 256, 256). The strongest."),
    COMPACT("Compact 4L", "prob5_compact.ptw", "cubeful_compact.ptw", "PureTD 4L", "Four hidden layers (512, 512, 256, 256): about 1.9 times faster, but weaker in full games (6 to 13 mEq per game in tests)."),
}

/** An evaluation engine (PureTD). All methods are blocking. */
interface AnalysisEngine {
    /** Progress and stop requests of the searches run while it is set (one-position analyses the user waits for). */
    var monitor: SearchMonitor?
        get() = null
        set(_) {}
    /** "PureTD" ("PureTD 4L" for the compact net); recorded with each analysis. */
    val name: String get() = ""
    /** Fast search is on: a small network prefilters the plays of searches of 2 plies or more; analyses made so are marked ([PREFILTER_LABEL]). */
    val prefilter: Boolean get() = false
    fun rankMoves(board: Board, ctx: CubeContext, d1: Int, d2: Int, plies: Int, played: Move?): RankResult
    fun chooseMove(board: Board, ctx: CubeContext, d1: Int, d2: Int, level: CpuLevel): Move
    /** The best play of this roll at 1-ply: its mover's cubeless chances, or null without a legal move. */
    fun bestPlayChances(board: Board, ctx: CubeContext, d1: Int, d2: Int): List<Float>? =
        rankMoves(board, ctx, d1, d2, 0, null).candidates.firstOrNull()?.probs
    fun cubeDecision(board: Board, ctx: CubeContext, plies: Int): CubeEval
    fun cubeDecisionAtLevel(board: Board, ctx: CubeContext, level: CpuLevel): CubeEval
    /** [cubeDecision] if it was the engine's last cube evaluation (free), otherwise null. */
    fun cachedCube(board: Board, ctx: CubeContext, plies: Int): CubeEval? = null
    fun luck(board: Board, ctx: CubeContext, d1: Int, d2: Int, firstRoll: Boolean): Float
    fun positionId(board: Board, onRoll: Int): String
    fun matchId(ctx: CubeContext, d1: Int, d2: Int): String
}
