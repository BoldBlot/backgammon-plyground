package com.boldblot.backgammonplyground.core

import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Aggregated summary statistics for one player in a game or match. */
data class PlayerSummaryStats(
    val checkerDecisions: Int = 0,
    val checkerErrors: Int = 0,
    val checkerBlunders: Int = 0,
    val checkerError: Double = 0.0,
    val checkerRawError: Double = 0.0,
    val checkerMwcCost: Double = 0.0,
    val doubleDecisions: Int = 0,
    val doubleErrors: Int = 0,
    val doubleBlunders: Int = 0,
    val doubleError: Double = 0.0,
    val doubleRawError: Double = 0.0,
    val doubleMwcCost: Double = 0.0,
    val wrongDoubleError: Double = 0.0,
    val wrongDoubleMwcCost: Double = 0.0,
    val missedDoubleError: Double = 0.0,
    val missedDoubleMwcCost: Double = 0.0,
    val takeDecisions: Int = 0,
    val takeErrors: Int = 0,
    val takeBlunders: Int = 0,
    val takeError: Double = 0.0,
    val takeRawError: Double = 0.0,
    val takeMwcCost: Double = 0.0,
    val wrongTakeError: Double = 0.0,
    val wrongTakeMwcCost: Double = 0.0,
    val wrongPassError: Double = 0.0,
    val wrongPassMwcCost: Double = 0.0,
    val moves: Int = 0,
    val rolls: Int = 0,
    val jokers: Int = 0,
    val luckEmg: Double = 0.0,
    val luckWeightedEmg: Double = 0.0,
    val luckMwcCost: Double = 0.0,
    val hasDetailed: Boolean = true,
) {
    val decisions: Int get() = checkerDecisions + doubleDecisions + takeDecisions
    val totalError: Double get() = checkerError + doubleError + takeError
    val totalRawError: Double get() = checkerRawError + doubleRawError + takeRawError
    val totalMwcCost: Double get() = checkerMwcCost + doubleMwcCost + takeMwcCost
    val totalMistakes: Int get() = checkerErrors + checkerBlunders + doubleErrors + doubleBlunders + takeErrors + takeBlunders
    val totalBlunders: Int get() = checkerBlunders + doubleBlunders + takeBlunders
    val checkerMistakes: Int get() = checkerErrors + checkerBlunders
    val doubleMistakes: Int get() = doubleErrors + doubleBlunders
    val takeMistakes: Int get() = takeErrors + takeBlunders
    val cubeDecisions: Int get() = doubleDecisions + takeDecisions
    val cubeError: Double get() = doubleError + takeError

    val pr: Double? get() = if (decisions == 0) null else XgRules.PR_SCALE * totalError / decisions
    val checkerPr: Double? get() = if (checkerDecisions == 0) null else XgRules.PR_SCALE * checkerError / checkerDecisions
    val cubePr: Double? get() = if (cubeDecisions == 0) null else XgRules.PR_SCALE * cubeError / cubeDecisions
    val avgError: Double? get() = if (decisions == 0) null else totalError / decisions
    val avgCheckerError: Double? get() = if (checkerDecisions == 0) null else checkerError / checkerDecisions
    val avgCubeError: Double? get() = if (cubeDecisions == 0) null else cubeError / cubeDecisions
    val avgLuck: Double? get() = if (rolls == 0) null else luckEmg / rolls

    operator fun plus(o: PlayerSummaryStats): PlayerSummaryStats = PlayerSummaryStats(
        checkerDecisions = checkerDecisions + o.checkerDecisions,
        checkerErrors = checkerErrors + o.checkerErrors,
        checkerBlunders = checkerBlunders + o.checkerBlunders,
        checkerError = checkerError + o.checkerError,
        checkerRawError = checkerRawError + o.checkerRawError,
        checkerMwcCost = checkerMwcCost + o.checkerMwcCost,
        doubleDecisions = doubleDecisions + o.doubleDecisions,
        doubleErrors = doubleErrors + o.doubleErrors,
        doubleBlunders = doubleBlunders + o.doubleBlunders,
        doubleError = doubleError + o.doubleError,
        doubleRawError = doubleRawError + o.doubleRawError,
        doubleMwcCost = doubleMwcCost + o.doubleMwcCost,
        wrongDoubleError = wrongDoubleError + o.wrongDoubleError,
        wrongDoubleMwcCost = wrongDoubleMwcCost + o.wrongDoubleMwcCost,
        missedDoubleError = missedDoubleError + o.missedDoubleError,
        missedDoubleMwcCost = missedDoubleMwcCost + o.missedDoubleMwcCost,
        takeDecisions = takeDecisions + o.takeDecisions,
        takeErrors = takeErrors + o.takeErrors,
        takeBlunders = takeBlunders + o.takeBlunders,
        takeError = takeError + o.takeError,
        takeRawError = takeRawError + o.takeRawError,
        takeMwcCost = takeMwcCost + o.takeMwcCost,
        wrongTakeError = wrongTakeError + o.wrongTakeError,
        wrongTakeMwcCost = wrongTakeMwcCost + o.wrongTakeMwcCost,
        wrongPassError = wrongPassError + o.wrongPassError,
        wrongPassMwcCost = wrongPassMwcCost + o.wrongPassMwcCost,
        moves = moves + o.moves,
        rolls = rolls + o.rolls,
        jokers = jokers + o.jokers,
        luckEmg = luckEmg + o.luckEmg,
        luckWeightedEmg = luckWeightedEmg + o.luckWeightedEmg,
        luckMwcCost = luckMwcCost + o.luckMwcCost,
        hasDetailed = hasDetailed && o.hasDetailed,
    )
}

/** Dice statistics for one player (or combined totals) in a game or match. */
data class PlayerDiceStats(
    val rolls: Int = 0,
    val doubles: Int = 0,
    val pips: Int = 0,
    val longestDoubleStreak: Int = 0,
    val barAttempts: Int = 0,
    val barEntered: Int = 0,
    val barExpectedSum: Double = 0.0,
    val raceRolls: Int = 0,
    val racePips: Int = 0,
    val raceDoubles: Int = 0,
    val hasDetailed: Boolean = true,
) {
    val doublesRatio: Double? get() = if (rolls == 0) null else doubles.toDouble() / rolls
    val averagePip: Double? get() = if (rolls == 0) null else pips.toDouble() / rolls
    val barEntryRate: Double? get() = if (barAttempts == 0) null else barEntered.toDouble() / barAttempts
    val barExpectedRate: Double? get() = if (barAttempts == 0) null else barExpectedSum / barAttempts
    val raceAveragePip: Double? get() = if (raceRolls == 0) null else racePips.toDouble() / raceRolls
    val raceDoublesRatio: Double? get() = if (raceRolls == 0) null else raceDoubles.toDouble() / raceRolls

    fun combine(o: PlayerDiceStats): PlayerDiceStats = PlayerDiceStats(
        rolls = rolls + o.rolls,
        doubles = doubles + o.doubles,
        pips = pips + o.pips,
        longestDoubleStreak = maxOf(longestDoubleStreak, o.longestDoubleStreak),
        barAttempts = barAttempts + o.barAttempts,
        barEntered = barEntered + o.barEntered,
        barExpectedSum = barExpectedSum + o.barExpectedSum,
        raceRolls = raceRolls + o.raceRolls,
        racePips = racePips + o.racePips,
        raceDoubles = raceDoubles + o.raceDoubles,
        hasDetailed = hasDetailed && o.hasDetailed,
    )
}

/** Per-half-move series point (normalized to [Player.HUMAN]'s perspective). */
data class HalfMovePoint(
    val index: Int,
    val player: Int,
    val probs: List<Float>?,
    val equity: Float?,
    val mwc: Float?,
    val checkerError: List<Double>,
    val doubleError: List<Double>,
    val takeError: List<Double>,
    val checkerMwcCost: List<Double>,
    val doubleMwcCost: List<Double>,
    val takeMwcCost: List<Double>,
    val checkerCount: List<Int>,
    val doubleCount: List<Int>,
    val takeCount: List<Int>,
)

/** Per-roll luck point (signed from [Player.HUMAN]'s perspective). */
data class LuckPoint(
    val index: Int,
    val player: Int,
    val signedLuckEmg: Double?,
    val signedLuckWeightedEmg: Double?,
    val signedLuckMwc: Double?,
)

/** Full analytics computed for one finished game. */
data class GameAnalytics(
    val gameNumber: Int,
    val scoreBefore: List<Int>,
    val result: GameResult,
    val finalCube: Int,
    val crawford: Boolean,
    val playerStats: List<PlayerSummaryStats>,
    val dice: List<PlayerDiceStats>,
    val totalDice: PlayerDiceStats,
    val halfMoves: List<HalfMovePoint>,
    val luckRolls: List<LuckPoint>,
    val luckAdjusted: Double?,
    val hasRecords: Boolean,
)

/** One row of the Match Game-per-Game table. */
data class GamePerGameRow(
    val gameNumber: Int,
    val scoreBefore: List<Int>,
    val youPr: Double?,
    val cpuPr: Double?,
    val youLuckLabel: String?,
)

/** Full analytics aggregated across a match or money session. */
data class MatchAnalytics(
    val matchLength: Int,
    val games: List<GameAnalytics>,
    val gamesWon: List<Int>,
    val scoreAfter: List<Int>,
    val playerStats: List<PlayerSummaryStats>,
    val dice: List<PlayerDiceStats>,
    val totalDice: PlayerDiceStats,
    val gamePerGame: List<GamePerGameRow>,
    val progression: List<Float?>,
    val gameStartIndices: List<Pair<Int, Int>>,
    val luckAdjustedSum: Double?,
    val humanLuckBasedMwc: Double?,
    val cpuLuckBasedMwc: Double?,
    val humanLuckBasedElo: Int?,
    val cpuLuckBasedElo: Int?,
    val eloBefore: Double?,
    val eloAfter: Double?,
)

/** Input for one game in match aggregation: [state] is null if records were cleared. */
data class GameRecordInput(
    val gameNumber: Int,
    val scoreBefore: List<Int>,
    val summary: GameSummary,
    val state: GameState?,
)

object SummaryAnalytics {

    /**
     * MWC multiplier for converting a normalized equity (EMG) delta at [cubeValue] into MWC (0..1).
     * Returns 0.0 when [matchLength] <= 0 (money game).
     */
    fun emgToMwcFactor(
        met: MatchEquityTable,
        matchLength: Int,
        score: List<Int>,
        crawford: Boolean,
        cubeValue: Int,
    ): Double {
        if (matchLength <= 0) return 0.0
        val a = matchLength - score[Player.HUMAN]
        val b = matchLength - score[Player.CPU]
        val win = met.after(a, b, crawford, cubeValue, 0)
        val lose = met.after(a, b, crawford, 0, cubeValue)
        return (win - lose) / 2.0
    }

    /** Converts [youEmg] (from [Player.HUMAN]'s view) to MWC (0..1) at [score] and [cubeValue]. */
    fun emgToMwc(
        met: MatchEquityTable,
        matchLength: Int,
        score: List<Int>,
        crawford: Boolean,
        cubeValue: Int,
        youEmg: Double,
    ): Double {
        if (matchLength <= 0) return 0.5
        val a = matchLength - score[Player.HUMAN]
        val b = matchLength - score[Player.CPU]
        val win = met.after(a, b, crawford, cubeValue, 0)
        val lose = met.after(a, b, crawford, 0, cubeValue)
        return (((win + lose) + youEmg * (win - lose)) / 2.0).coerceIn(0.0, 1.0)
    }

    /**
     * FIBS implied Elo from luck-adjusted MWC [humanMwc] (0..1) over a match of [matchLength] points,
     * symmetric around 1600: P = 1 / (1 + 10^(-D * sqrt(N) / 2000)).
     */
    fun luckBasedElo(humanMwc: Double, matchLength: Int): Pair<Int, Int>? {
        if (matchLength <= 0) return null
        val p = humanMwc.coerceIn(0.0001, 0.9999)
        val d = 2000.0 * log10(p / (1.0 - p)) / sqrt(matchLength.toDouble())
        return (1600.0 + d / 2.0).roundToInt() to (1600.0 - d / 2.0).roundToInt()
    }

    /** Computes full analytics for a single game from its [state] (and/or fallback [summary]). */
    fun analyzeGame(
        gameNumber: Int,
        scoreBefore: List<Int>,
        summary: GameSummary,
        state: GameState?,
        matchLength: Int,
        met: MatchEquityTable = MatchEquityTable(),
    ): GameAnalytics {
        if (state == null) {
            val stats = summary.performance.map { p ->
                PlayerSummaryStats(
                    checkerDecisions = p.checkerDecisions,
                    checkerErrors = p.checkerErrors,
                    checkerBlunders = p.checkerBlunders,
                    checkerError = p.checkerError,
                    doubleDecisions = p.doubleDecisions,
                    doubleErrors = p.doubleErrors,
                    doubleBlunders = p.doubleBlunders,
                    doubleError = p.doubleError,
                    takeDecisions = p.takeDecisions,
                    takeErrors = p.takeErrors,
                    takeBlunders = p.takeBlunders,
                    takeError = p.takeError,
                    moves = p.moves,
                    rolls = p.rolls,
                    luckEmg = p.luck,
                    hasDetailed = false,
                )
            }
            val dice = summary.dice.map { d ->
                PlayerDiceStats(
                    rolls = d.rolls,
                    doubles = d.doubles,
                    pips = d.pips,
                    hasDetailed = false,
                )
            }
            return GameAnalytics(
                gameNumber = gameNumber,
                scoreBefore = scoreBefore,
                result = summary.result,
                finalCube = summary.finalCube,
                crawford = summary.crawford,
                playerStats = stats,
                dice = dice,
                totalDice = dice[0].combine(dice[1]),
                halfMoves = emptyList(),
                luckRolls = emptyList(),
                luckAdjusted = summary.luckAdjusted,
                hasRecords = false,
            )
        }

        val factor = XgRules.errorFactor(matchLength).toDouble()
        val stats = MutableList(2) { PlayerSummaryStats() }
        val rollCubes = state.rollCubes()
        val rollScore = state.decisions.firstOrNull()?.score ?: scoreBefore

        // Roll & luck accumulation
        val luckRolls = ArrayList<LuckPoint>(state.rolls.size)
        for ((i, r) in state.rolls.withIndex()) {
            val p = r.player
            val l = r.luck
            val cube = rollCubes[i]
            val mwcFactor = emgToMwcFactor(met, matchLength, rollScore, state.crawford, cube)
            val joker = if (l != null && l >= Labels.VERY_LUCKY) 1 else 0
            val lDouble = l?.toDouble() ?: 0.0
            stats[p] = stats[p].copy(
                rolls = stats[p].rolls + 1,
                jokers = stats[p].jokers + joker,
                luckEmg = stats[p].luckEmg + lDouble,
                luckWeightedEmg = stats[p].luckWeightedEmg + lDouble * cube,
                luckMwcCost = stats[p].luckMwcCost + lDouble * mwcFactor,
            )
            val sign = if (p == Player.HUMAN) 1.0 else -1.0
            luckRolls += LuckPoint(
                index = i,
                player = p,
                signedLuckEmg = l?.let { it.toDouble() * sign },
                signedLuckWeightedEmg = l?.let { it.toDouble() * cube * sign },
                signedLuckMwc = l?.let { it.toDouble() * mwcFactor * sign },
            )
        }

        // Decision & half-move accumulation
        val halfMoves = ArrayList<HalfMovePoint>()
        var pendingActor = -1
        var pendingCubeEval: CubeEval? = null
        var pendingCubePlayer = -1
        var pendingDoubleErr = DoubleArray(2)
        var pendingTakeErr = DoubleArray(2)
        var pendingDoubleMwc = DoubleArray(2)
        var pendingTakeMwc = DoubleArray(2)
        var pendingDoubleCnt = IntArray(2)
        var pendingTakeCnt = IntArray(2)
        var hasPendingCube = false

        fun flushPendingAsTerminal(passed: Boolean = false) {
            if (!hasPendingCube) return
            val eval = pendingCubeEval
            val probs = eval?.probs?.takeIf { it.size >= 5 }?.let {
                if (pendingCubePlayer == Player.HUMAN) it else invertProbs(it)
            }
            val eq = eval?.let { e ->
                val raw = if (passed) e.doublePass else minOf(e.doubleTake, e.doublePass)
                if (pendingCubePlayer == Player.HUMAN) raw else -raw
            }
            val lastDec = state.decisions.lastOrNull()
            val mwc = if (eq != null && matchLength > 0 && lastDec != null) {
                emgToMwc(met, matchLength, lastDec.score, lastDec.crawford, lastDec.cube.value, eq.toDouble()).toFloat()
            } else null
            halfMoves += HalfMovePoint(
                index = halfMoves.size,
                player = if (pendingActor >= 0) pendingActor else Player.HUMAN,
                probs = probs,
                equity = eq,
                mwc = mwc,
                checkerError = listOf(0.0, 0.0),
                doubleError = pendingDoubleErr.toList(),
                takeError = pendingTakeErr.toList(),
                checkerMwcCost = listOf(0.0, 0.0),
                doubleMwcCost = pendingDoubleMwc.toList(),
                takeMwcCost = pendingTakeMwc.toList(),
                checkerCount = listOf(0, 0),
                doubleCount = pendingDoubleCnt.toList(),
                takeCount = pendingTakeCnt.toList(),
            )
            pendingDoubleErr = DoubleArray(2)
            pendingTakeErr = DoubleArray(2)
            pendingDoubleMwc = DoubleArray(2)
            pendingTakeMwc = DoubleArray(2)
            pendingDoubleCnt = IntArray(2)
            pendingTakeCnt = IntArray(2)
            pendingCubeEval = null
            pendingCubePlayer = -1
            pendingActor = -1
            hasPendingCube = false
        }

        for (d in state.decisions) {
            val p = d.player
            val t = d.firstTry
            val kind = t?.kind ?: d.kind
            val counted = t?.counted ?: d.counted
            val rawErr = (t?.error ?: d.error)?.toDouble() ?: 0.0
            val weightedErr = rawErr * factor
            val sev = XgRules.severity(weightedErr.toFloat())
            val isErr = if (sev.atLeast(Severity.ERROR) && sev != Severity.BLUNDER) 1 else 0
            val isBlunder = if (sev == Severity.BLUNDER) 1 else 0
            val mwcFactor = emgToMwcFactor(met, matchLength, d.score, d.crawford, d.cube.value)
            val mwcCost = rawErr * mwcFactor

            when (kind) {
                DecisionKind.CHECKER -> {
                    if (counted) {
                        stats[p] = stats[p].copy(
                            moves = stats[p].moves + 1,
                            checkerDecisions = stats[p].checkerDecisions + 1,
                            checkerError = stats[p].checkerError + weightedErr,
                            checkerRawError = stats[p].checkerRawError + rawErr,
                            checkerErrors = stats[p].checkerErrors + isErr,
                            checkerBlunders = stats[p].checkerBlunders + isBlunder,
                            checkerMwcCost = stats[p].checkerMwcCost + mwcCost,
                        )
                    } else {
                        stats[p] = stats[p].copy(moves = stats[p].moves + 1)
                    }
                    val checkerErr = DoubleArray(2)
                    val checkerMwc = DoubleArray(2)
                    val checkerCnt = IntArray(2)
                    if (counted) {
                        checkerErr[p] = weightedErr
                        checkerMwc[p] = mwcCost
                        checkerCnt[p] = 1
                    }
                    val ch = d.checker
                    val playedIdx = d.reviewIndex ?: ch?.playedIndex
                    val playedCand = playedIdx?.let { ch?.candidates?.getOrNull(it) }
                    val noLegal = ch != null && ch.candidates.isEmpty()
                    val rawProbs = playedCand?.probs?.takeIf { it.size >= 5 }
                        ?: ch?.candidates?.firstOrNull()?.probs?.takeIf { it.size >= 5 }
                    val youProbs = when {
                        rawProbs != null -> if (p == Player.HUMAN) rawProbs else invertProbs(rawProbs)
                        noLegal && pendingCubeEval != null && pendingCubeEval!!.probs.size >= 5 ->
                            if (pendingCubePlayer == Player.HUMAN) pendingCubeEval!!.probs else invertProbs(pendingCubeEval!!.probs)
                        else -> null
                    }
                    val hasCand = ch != null && ch.candidates.isNotEmpty()
                    val rawEq = when {
                        playedCand != null -> playedCand.equity
                        hasCand -> ch!!.playedEquity
                        else -> null
                    }
                    val youEq = when {
                        rawEq != null -> if (p == Player.HUMAN) rawEq else -rawEq
                        noLegal && pendingCubeEval != null ->
                            if (pendingCubePlayer == Player.HUMAN) pendingCubeEval!!.noDouble else -pendingCubeEval!!.noDouble
                        else -> null
                    }
                    val youMwc = if (youEq != null && matchLength > 0) {
                        emgToMwc(met, matchLength, d.score, d.crawford, d.cube.value, youEq.toDouble()).toFloat()
                    } else null

                    halfMoves += HalfMovePoint(
                        index = halfMoves.size,
                        player = p,
                        probs = youProbs,
                        equity = youEq,
                        mwc = youMwc,
                        checkerError = checkerErr.toList(),
                        doubleError = pendingDoubleErr.toList(),
                        takeError = pendingTakeErr.toList(),
                        checkerMwcCost = checkerMwc.toList(),
                        doubleMwcCost = pendingDoubleMwc.toList(),
                        takeMwcCost = pendingTakeMwc.toList(),
                        checkerCount = checkerCnt.toList(),
                        doubleCount = pendingDoubleCnt.toList(),
                        takeCount = pendingTakeCnt.toList(),
                    )
                    pendingDoubleErr = DoubleArray(2)
                    pendingTakeErr = DoubleArray(2)
                    pendingDoubleMwc = DoubleArray(2)
                    pendingTakeMwc = DoubleArray(2)
                    pendingDoubleCnt = IntArray(2)
                    pendingTakeCnt = IntArray(2)
                    pendingCubeEval = null
                    pendingCubePlayer = -1
                    pendingActor = -1
                    hasPendingCube = false
                }
                DecisionKind.DOUBLE, DecisionKind.NO_DOUBLE, DecisionKind.RACCOON, DecisionKind.NO_RACCOON -> {
                    val isDouble = kind == DecisionKind.DOUBLE || kind == DecisionKind.RACCOON
                    if (counted) {
                        stats[p] = stats[p].copy(
                            doubleDecisions = stats[p].doubleDecisions + 1,
                            doubleError = stats[p].doubleError + weightedErr,
                            doubleRawError = stats[p].doubleRawError + rawErr,
                            doubleErrors = stats[p].doubleErrors + isErr,
                            doubleBlunders = stats[p].doubleBlunders + isBlunder,
                            doubleMwcCost = stats[p].doubleMwcCost + mwcCost,
                            wrongDoubleError = stats[p].wrongDoubleError + if (isDouble) weightedErr else 0.0,
                            wrongDoubleMwcCost = stats[p].wrongDoubleMwcCost + if (isDouble) mwcCost else 0.0,
                            missedDoubleError = stats[p].missedDoubleError + if (!isDouble) weightedErr else 0.0,
                            missedDoubleMwcCost = stats[p].missedDoubleMwcCost + if (!isDouble) mwcCost else 0.0,
                        )
                        pendingDoubleErr[p] += weightedErr
                        pendingDoubleMwc[p] += mwcCost
                        pendingDoubleCnt[p] += 1
                    }
                    if (d.cubeEval != null) {
                        pendingCubeEval = d.cubeEval
                        pendingCubePlayer = p
                    }
                    if (pendingActor < 0) pendingActor = p
                    hasPendingCube = true
                }
                DecisionKind.TAKE, DecisionKind.PASS, DecisionKind.BEAVER -> {
                    val isPass = kind == DecisionKind.PASS
                    if (counted) {
                        stats[p] = stats[p].copy(
                            takeDecisions = stats[p].takeDecisions + 1,
                            takeError = stats[p].takeError + weightedErr,
                            takeRawError = stats[p].takeRawError + rawErr,
                            takeErrors = stats[p].takeErrors + isErr,
                            takeBlunders = stats[p].takeBlunders + isBlunder,
                            takeMwcCost = stats[p].takeMwcCost + mwcCost,
                            wrongTakeError = stats[p].wrongTakeError + if (!isPass) weightedErr else 0.0,
                            wrongTakeMwcCost = stats[p].wrongTakeMwcCost + if (!isPass) mwcCost else 0.0,
                            wrongPassError = stats[p].wrongPassError + if (isPass) weightedErr else 0.0,
                            wrongPassMwcCost = stats[p].wrongPassMwcCost + if (isPass) mwcCost else 0.0,
                        )
                        pendingTakeErr[p] += weightedErr
                        pendingTakeMwc[p] += mwcCost
                        pendingTakeCnt[p] += 1
                    }
                    if (d.cubeEval != null) {
                        pendingCubeEval = d.cubeEval
                        pendingCubePlayer = Player.other(p)
                    }
                    if (pendingActor < 0) pendingActor = Player.other(p)
                    hasPendingCube = true
                    if (isPass) flushPendingAsTerminal(passed = true)
                }
            }
        }
        flushPendingAsTerminal(passed = false)

        val diceStats = computeDiceStats(state)
        val result = state.result ?: summary.result
        val luckAdj = summary.luckAdjusted ?: Summaries.luckAdjusted(state, matchLength)

        return GameAnalytics(
            gameNumber = gameNumber,
            scoreBefore = scoreBefore,
            result = result,
            finalCube = state.cube.value,
            crawford = state.crawford,
            playerStats = stats,
            dice = diceStats,
            totalDice = diceStats[0].combine(diceStats[1]),
            halfMoves = halfMoves,
            luckRolls = luckRolls,
            luckAdjusted = luckAdj,
            hasRecords = true,
        )
    }

    /** Computes detailed dice statistics (doubles streaks, bar entry actual/expected, race dice) from [state]. */
    fun computeDiceStats(state: GameState): List<PlayerDiceStats> {
        val rolls = IntArray(2)
        val doubles = IntArray(2)
        val pips = IntArray(2)
        val curStreak = IntArray(2)
        val bestStreak = IntArray(2)
        val barAttempts = IntArray(2)
        val barEntered = IntArray(2)
        val barExpected = DoubleArray(2)
        val raceRolls = IntArray(2)
        val racePips = IntArray(2)
        val raceDoubles = IntArray(2)

        for (r in state.rolls) {
            if (r.opening) continue
            val p = r.player
            rolls[p]++
            pips[p] += r.dice.pips
            if (r.dice.isDouble) {
                doubles[p]++
                curStreak[p]++
                bestStreak[p] = maxOf(bestStreak[p], curStreak[p])
            } else {
                curStreak[p] = 0
            }
        }

        // Skip the opening checker move if the game started with an opening roll.
        val hasOpening = state.rolls.firstOrNull()?.opening == true
        var skippedOpening = !hasOpening
        for (d in state.decisions) {
            if (d.kind != DecisionKind.CHECKER || d.dice == null) continue
            if (!skippedOpening) {
                skippedOpening = true
                continue
            }
            val p = d.player
            val b = d.board
            if (b.bar(p) > 0) {
                val opp = Player.other(p)
                val closed = (0..5).count { b.count(opp, it) >= 2 }
                if (closed < 6) {
                    barAttempts[p]++
                    barExpected[p] += (36.0 - closed * closed) / 36.0
                    val entered = when {
                        d.move != null -> d.move.steps.any { it.from == BAR }
                        d.illegal != null -> d.illegal.steps.any { it.from == BAR }
                        else -> false
                    }
                    if (entered) barEntered[p]++
                }
            }
            if (b.isRace()) {
                raceRolls[p]++
                racePips[p] += d.dice.pips
                if (d.dice.isDouble) raceDoubles[p]++
            }
        }

        return List(2) { p ->
            PlayerDiceStats(
                rolls = rolls[p],
                doubles = doubles[p],
                pips = pips[p],
                longestDoubleStreak = bestStreak[p],
                barAttempts = barAttempts[p],
                barEntered = barEntered[p],
                barExpectedSum = barExpected[p],
                raceRolls = raceRolls[p],
                racePips = racePips[p],
                raceDoubles = raceDoubles[p],
                hasDetailed = true,
            )
        }
    }

    /** Aggregates match-level analytics across [games] (in game number order). */
    fun analyzeMatch(
        matchLength: Int,
        games: List<GameRecordInput>,
        eloBefore: Double? = null,
        eloAfter: Double? = null,
        met: MatchEquityTable = MatchEquityTable(),
    ): MatchAnalytics {
        val analyzed = games.map { g ->
            analyzeGame(g.gameNumber, g.scoreBefore, g.summary, g.state, matchLength, met)
        }
        val youStats = analyzed.fold(PlayerSummaryStats()) { acc, g -> acc + g.playerStats[0] }
        val cpuStats = analyzed.fold(PlayerSummaryStats()) { acc, g -> acc + g.playerStats[1] }
        val youDice = analyzed.fold(PlayerDiceStats()) { acc, g -> acc.combine(g.dice[0]) }
        val cpuDice = analyzed.fold(PlayerDiceStats()) { acc, g -> acc.combine(g.dice[1]) }
        val gamesWon = listOf(
            analyzed.count { it.result.winner == Player.HUMAN },
            analyzed.count { it.result.winner == Player.CPU },
        )
        val last = analyzed.lastOrNull()
        val scoreAfter = if (last == null) listOf(0, 0) else {
            val s = last.scoreBefore.toMutableList()
            s[last.result.winner] += last.result.points
            s
        }
        val gamePerGame = analyzed.map { g ->
            GamePerGameRow(
                gameNumber = g.gameNumber,
                scoreBefore = g.scoreBefore,
                youPr = g.playerStats[0].pr,
                cpuPr = g.playerStats[1].pr,
                youLuckLabel = XgRules.luckRating(g.playerStats[0].luckEmg, g.playerStats[0].rolls),
            )
        }
        val progression = ArrayList<Float?>()
        val starts = ArrayList<Pair<Int, Int>>()
        for (g in analyzed) {
            if (g.halfMoves.isNotEmpty()) {
                starts += progression.size to g.gameNumber
                g.halfMoves.forEach { progression += it.mwc }
            }
        }
        val luckAdjustedSum = analyzed.map { it.luckAdjusted }
            .takeIf { list -> list.isNotEmpty() && list.all { it != null } }
            ?.sumOf { it!! }
        val humanLuckMwc = if (matchLength > 0 && luckAdjustedSum != null) (0.5 + luckAdjustedSum).coerceIn(0.0, 1.0) else null
        val cpuLuckMwc = humanLuckMwc?.let { 1.0 - it }
        val elos = if (humanLuckMwc != null && matchLength > 0) luckBasedElo(humanLuckMwc, matchLength) else null

        return MatchAnalytics(
            matchLength = matchLength,
            games = analyzed,
            gamesWon = gamesWon,
            scoreAfter = scoreAfter,
            playerStats = listOf(youStats, cpuStats),
            dice = listOf(youDice, cpuDice),
            totalDice = youDice.combine(cpuDice),
            gamePerGame = gamePerGame,
            progression = progression,
            gameStartIndices = starts,
            luckAdjustedSum = luckAdjustedSum,
            humanLuckBasedMwc = humanLuckMwc,
            cpuLuckBasedMwc = cpuLuckMwc,
            humanLuckBasedElo = elos?.first,
            cpuLuckBasedElo = elos?.second,
            eloBefore = eloBefore,
            eloAfter = eloAfter,
        )
    }
}
