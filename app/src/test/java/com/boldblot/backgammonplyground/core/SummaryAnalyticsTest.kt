package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sqrt

class SummaryAnalyticsTest {

    private fun side(vararg pairs: Pair<Int, Int>): IntArray {
        val s = IntArray(25)
        for ((point, n) in pairs) s[if (point == 25) BAR else point - 1] = n
        return s
    }

    private fun checkerAnalysis(
        equity: Float,
        probs: List<Float> = listOf(0.60f, 0.15f, 0.01f, 0.10f, 0.01f),
        bestEquity: Float = equity,
    ): CheckerAnalysis = CheckerAnalysis(
        candidates = listOf(Candidate(Move(listOf(Step(23, 20))), bestEquity, probs, plies = 3)),
        playedIndex = 0,
        playedEquity = equity,
        bestEquity = bestEquity,
        worstEquity = equity,
        legalMoves = 2,
        plies = 3,
    )

    private fun cubeEval(
        noDouble: Float = 0.4f,
        doubleTake: Float = 0.6f,
        doublePass: Float = 1.0f,
        probs: List<Float> = listOf(0.70f, 0.18f, 0.02f, 0.08f, 0.01f),
    ): CubeEval = CubeEval(
        noDouble = noDouble,
        doubleTake = doubleTake,
        doublePass = doublePass,
        optimal = maxOf(noDouble, minOf(doubleTake, doublePass)),
        shouldDouble = minOf(doubleTake, doublePass) > noDouble,
        shouldTake = doubleTake <= doublePass,
        optional = false,
        cubeAvailable = true,
        probs = probs,
        engine = "PureTD",
        plies = 30,
    )

    @Test
    fun emgToMwcAndFactor() {
        val met = MatchEquityTable()
        // Money game factor is 0 and emgToMwc is neutral 0.5.
        assertEquals(0.0, SummaryAnalytics.emgToMwcFactor(met, 0, listOf(0, 0), false, 1), 1e-9)
        assertEquals(0.5, SummaryAnalytics.emgToMwc(met, 0, listOf(0, 0), false, 1, 0.75), 1e-9)

        // 1-point match (DMP): winning gives 1.0, losing gives 0.0 -> factor = 0.5.
        assertEquals(0.5, SummaryAnalytics.emgToMwcFactor(met, 1, listOf(0, 0), false, 1), 1e-9)
        assertEquals(0.5, SummaryAnalytics.emgToMwc(met, 1, listOf(0, 0), false, 1, 0.0), 1e-9)
        assertEquals(0.75, SummaryAnalytics.emgToMwc(met, 1, listOf(0, 0), false, 1, 0.5), 1e-9)
        assertEquals(1.0, SummaryAnalytics.emgToMwc(met, 1, listOf(0, 0), false, 1, 1.5), 1e-9)
        assertEquals(0.0, SummaryAnalytics.emgToMwc(met, 1, listOf(0, 0), false, 1, -1.5), 1e-9)

        // Cube 2 doubles the MWC swing compared with cube 1 when still inside the match score.
        val f1 = SummaryAnalytics.emgToMwcFactor(met, 5, listOf(0, 0), false, 1)
        val f2 = SummaryAnalytics.emgToMwcFactor(met, 5, listOf(0, 0), false, 2)
        assertTrue(f2 > f1)
        val expectedF2 = (met.after(5, 5, false, 2, 0) - met.after(5, 5, false, 0, 2)) / 2.0
        assertEquals(expectedF2, f2, 1e-9)
    }

    @Test
    fun luckBasedEloMatchesFibsFormula() {
        assertNull(SummaryAnalytics.luckBasedElo(0.6, matchLength = 0))
        assertEquals(1600 to 1600, SummaryAnalytics.luckBasedElo(0.5, matchLength = 7))

        val p = 0.65
        val length = 9
        val expectedDelta = 2000.0 * log10(p / (1.0 - p)) / sqrt(length.toDouble())
        val expectedHuman = (1600.0 + expectedDelta / 2.0).roundToInt()
        val expectedCpu = (1600.0 - expectedDelta / 2.0).roundToInt()
        val actual = SummaryAnalytics.luckBasedElo(p, length)!!
        assertEquals(expectedHuman, actual.first)
        assertEquals(expectedCpu, actual.second)
        assertTrue(actual.first > 1600 && actual.second < 1600)
    }

    @Test
    fun analyzeGameSplitsErrorsCostsJokersAndUnanalyzedGaps() {
        val met = MatchEquityTable()
        val score = listOf(1, 2)
        val matchLen = 5
        val factor1 = SummaryAnalytics.emgToMwcFactor(met, matchLen, score, crawford = false, cubeValue = 1)
        val factor2 = SummaryAnalytics.emgToMwcFactor(met, matchLen, score, crawford = false, cubeValue = 2)

        val dWrongDouble = DecisionRecord(
            player = Player.HUMAN,
            kind = DecisionKind.DOUBLE,
            board = Board.INITIAL,
            cube = CubeState(1, -1),
            score = score,
            crawford = false,
            cubeEval = cubeEval(noDouble = 0.5f, doubleTake = 0.2f),
            error = 0.050f,
            counted = true,
        )
        val dWrongTake = DecisionRecord(
            player = Player.CPU,
            kind = DecisionKind.TAKE,
            board = Board.INITIAL,
            cube = CubeState(1, -1),
            score = score,
            crawford = false,
            cubeEval = cubeEval(doubleTake = -0.3f, doublePass = 1.0f),
            error = 0.090f,
            counted = true,
        )
        val dMissedDoubleWithFirstTry = DecisionRecord(
            player = Player.HUMAN,
            kind = DecisionKind.DOUBLE,
            board = Board.INITIAL,
            cube = CubeState(2, Player.CPU),
            score = score,
            crawford = false,
            cubeEval = cubeEval(probs = listOf(0.8f, 0.2f, 0f, 0.05f, 0f)),
            error = 0.0f,
            counted = false,
            firstTry = FirstTry(
                kind = DecisionKind.NO_DOUBLE,
                error = 0.030f,
                counted = true,
            ),
        )
        val dCheckerHuman = DecisionRecord(
            player = Player.HUMAN,
            kind = DecisionKind.CHECKER,
            board = Board.INITIAL,
            cube = CubeState(2, Player.HUMAN),
            score = score,
            crawford = false,
            dice = Dice(6, 5),
            checker = checkerAnalysis(equity = 0.20f, bestEquity = 0.30f),
            error = 0.100f,
            counted = true,
        )
        // CPU checker decision without analysis -> gap in series (null probs/equity/mwc).
        val dCheckerCpuUnanalyzed = DecisionRecord(
            player = Player.CPU,
            kind = DecisionKind.CHECKER,
            board = Board.INITIAL,
            cube = CubeState(2, Player.HUMAN),
            score = score,
            crawford = false,
            dice = Dice(4, 2),
            checker = null,
            error = null,
            counted = false,
        )
        // Dance (no legal moves) has empty candidates -> also gap in series rather than fake 0.0 equity.
        val dDance = DecisionRecord(
            player = Player.CPU,
            kind = DecisionKind.CHECKER,
            board = Board.INITIAL,
            cube = CubeState(2, Player.HUMAN),
            score = score,
            crawford = false,
            dice = Dice(6, 6),
            checker = CheckerAnalysis(
                candidates = emptyList(),
                playedIndex = 0,
                playedEquity = 0f,
                bestEquity = 0f,
                worstEquity = 0f,
                legalMoves = 0,
                plies = 1,
            ),
            error = 0f,
            counted = false,
        )
        // Terminal double + pass at end of game (CPU doubles, Human passes).
        val dPass = DecisionRecord(
            player = Player.HUMAN,
            kind = DecisionKind.PASS,
            board = Board.INITIAL,
            cube = CubeState(2, Player.HUMAN),
            score = score,
            crawford = false,
            cubeEval = cubeEval(doubleTake = 0.3f, doublePass = 1.0f),
            error = 0.045f,
            counted = true,
        )

        val rolls = listOf(
            RollRecord(Player.HUMAN, Dice(6, 5), luck = 0.25f, opening = true, cube = 1),
            RollRecord(Player.CPU, Dice(4, 2), luck = -0.10f, opening = false, cube = 2),
            RollRecord(Player.CPU, Dice(6, 6), luck = 0.249f, opening = false, cube = 2),
        )
        val result = GameResult(Player.HUMAN, WinType.SINGLE, 2)
        val state = GameState(
            board = Board.INITIAL,
            cube = CubeState(2, Player.HUMAN),
            crawford = false,
            decisions = listOf(
                dWrongDouble,
                dWrongTake,
                dCheckerHuman,
                dMissedDoubleWithFirstTry,
                dCheckerCpuUnanalyzed,
                dDance,
                dPass,
            ),
            rolls = rolls,
            result = result,
        )
        val summary = Summaries.of(state, matchLen)
        val ga = SummaryAnalytics.analyzeGame(1, score, summary, state, matchLen, met)

        val you = ga.playerStats[Player.HUMAN]
        val cpu = ga.playerStats[Player.CPU]

        assertEquals(1, you.checkerDecisions)
        assertEquals(0, you.checkerErrors)
        assertEquals(1, you.checkerBlunders)
        assertEquals(0.100, you.checkerError, 1e-6)
        assertEquals(0.100 * factor2, you.checkerMwcCost, 1e-6)

        // Human had 1 wrong double (0.050 at cube 1) and 1 firstTry missed double (0.030 at cube 2).
        assertEquals(2, you.doubleDecisions)
        assertEquals(2, you.doubleErrors)
        assertEquals(0, you.doubleBlunders)
        assertEquals(0.050, you.wrongDoubleError, 1e-6)
        assertEquals(0.030, you.missedDoubleError, 1e-6)
        assertEquals(0.050 * factor1, you.wrongDoubleMwcCost, 1e-6)
        assertEquals(0.030 * factor2, you.missedDoubleMwcCost, 1e-6)

        // Human also had 1 wrong pass (0.045 at cube 2 -> Error).
        assertEquals(1, you.takeDecisions)
        assertEquals(1, you.takeErrors)
        assertEquals(0, you.takeBlunders)
        assertEquals(0.0, you.wrongTakeError, 1e-6)
        assertEquals(0.045, you.wrongPassError, 1e-6)
        assertEquals(0.045 * factor2, you.wrongPassMwcCost, 1e-6)

        // CPU had 1 wrong take (0.090 at cube 1 -> blunder).
        assertEquals(1, cpu.takeDecisions)
        assertEquals(0, cpu.takeErrors)
        assertEquals(1, cpu.takeBlunders)
        assertEquals(0.090, cpu.wrongTakeError, 1e-6)
        assertEquals(0.0, cpu.wrongPassError, 1e-6)
        assertEquals(0.090 * factor1, cpu.wrongTakeMwcCost, 1e-6)

        // Jokers: 0.25 counts, 0.249 does not; luck weighted by cube.
        assertEquals(1, you.jokers)
        assertEquals(0.25, you.luckEmg, 1e-6)
        assertEquals(0.25 * 1, you.luckWeightedEmg, 1e-6)
        assertEquals(0.25 * factor1, you.luckMwcCost, 1e-6)

        assertEquals(0, cpu.jokers)
        assertEquals(-0.10 + 0.249, cpu.luckEmg, 1e-5)
        assertEquals((-0.10 + 0.249) * 2.0, cpu.luckWeightedEmg, 1e-5)

        // Series points:
        // [0] dWrongDouble + dWrongTake + dCheckerHuman
        // [1] dMissedDoubleWithFirstTry + dCheckerCpuUnanalyzed (unanalyzed checker gap)
        // [2] dDance (no legal moves gap)
        // [3] dPass (CPU offered double -> inverted CPU probs -> Human perspective)
        assertEquals(4, ga.halfMoves.size)
        assertEquals(0.60f, ga.halfMoves[0].probs!![0], 1e-4f)
        assertEquals(0.050, ga.halfMoves[0].doubleError[Player.HUMAN], 1e-6)
        assertEquals(0.090, ga.halfMoves[0].takeError[Player.CPU], 1e-6)

        // Unanalyzed move and dance must leave null gaps (no interpolation / no fake 0 equity).
        assertNull(ga.halfMoves[1].equity)
        assertNull(ga.halfMoves[1].probs)
        assertNull(ga.halfMoves[1].mwc)
        assertNull(ga.halfMoves[2].equity)
        assertNull(ga.halfMoves[2].probs)
        assertNull(ga.halfMoves[2].mwc)

        // Terminal pass flushes CPU's cube probs inverted to Human perspective (1 - 0.70 = 0.30).
        val passPt = ga.halfMoves[3]
        assertEquals(Player.CPU, passPt.player)
        assertEquals(0.30f, passPt.probs!![0], 1e-4f)
        assertEquals(0.045, passPt.takeError[Player.HUMAN], 1e-6)
    }

    @Test
    fun onePointMatchUsesFactorForPrButRawErrorForMwc() {
        val met = MatchEquityTable()
        val d = DecisionRecord(
            player = Player.HUMAN,
            kind = DecisionKind.CHECKER,
            board = Board.INITIAL,
            cube = CubeState(),
            score = listOf(0, 0),
            crawford = false,
            dice = Dice(3, 1),
            checker = checkerAnalysis(equity = 0.1f, bestEquity = 0.16f),
            error = 0.060f, // * 1.5 = 0.090 -> blunder
            counted = true,
        )
        val state = GameState(
            decisions = listOf(d),
            rolls = listOf(RollRecord(Player.HUMAN, Dice(3, 1), luck = 0f, opening = true, cube = 1)),
            result = GameResult(Player.HUMAN, WinType.SINGLE, 1),
        )
        val ga = SummaryAnalytics.analyzeGame(1, listOf(0, 0), Summaries.of(state, 1), state, 1, met)
        val you = ga.playerStats[Player.HUMAN]
        assertEquals(0.090, you.checkerError, 1e-5)
        assertEquals(0.060, you.checkerRawError, 1e-5)
        assertEquals(1, you.checkerBlunders)
        // At 1-away / 1-away cube 1, factor = 0.5 -> MWC cost uses raw error 0.060 * 0.5 = 0.030.
        assertEquals(0.030, you.checkerMwcCost, 1e-5)
    }

    @Test
    fun clearedRecordsFallbackUsesSavedSummary() {
        val summary = GameSummary(
            result = GameResult(Player.CPU, WinType.GAMMON, 2),
            performance = listOf(
                PerformanceTotals(checkerDecisions = 4, checkerError = 0.080),
                PerformanceTotals(checkerDecisions = 4, checkerError = 0.020),
            ),
            dice = listOf(
                DiceTotals().add(Dice(6, 5)).add(Dice(4, 4)),
                DiceTotals().add(Dice(3, 1)),
            ),
            crawford = false,
            finalCube = 2,
            luckAdjusted = -0.12,
        )
        val ga = SummaryAnalytics.analyzeGame(2, listOf(1, 0), summary, state = null, matchLength = 5)
        assertFalse(ga.hasRecords)
        assertFalse(ga.playerStats[0].hasDetailed)
        assertFalse(ga.dice[0].hasDetailed)
        assertEquals(2, ga.dice[0].rolls)
        assertEquals(1, ga.dice[0].doubles)
        assertEquals(27, ga.dice[0].pips)
        assertEquals(10.0, ga.playerStats[0].pr!!, 1e-6)
        assertTrue(ga.halfMoves.isEmpty())
        assertEquals(-0.12, ga.luckAdjusted!!, 1e-6)
    }

    @Test
    fun diceStatsStreaksBarEntriesClosedOutAndRace() {
        // Non-closed bar board: CPU has 2 points made in CPU home (points 1 and 2 -> indices 0, 1).
        val humanBar = Board.fromSides(
            side(25 to 1, 6 to 14),
            side(1 to 2, 2 to 2, 10 to 11),
        )
        // Closed-out bar board: CPU has points 1..6 all >= 2.
        val humanClosed = Board.fromSides(
            side(25 to 1, 6 to 14),
            side(1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 6 to 5),
        )
        // Pure race board: human on point 5 (idx 4), CPU on point 5 (idx 4) -> 23 - 4 = 19 > 4 -> race.
        val raceBoard = Board.fromSides(side(5 to 15), side(5 to 15))

        val rolls = listOf(
            RollRecord(Player.HUMAN, Dice(6, 6), opening = true), // excluded from rolls/streaks
            RollRecord(Player.HUMAN, Dice(5, 5)),
            RollRecord(Player.CPU, Dice(3, 1)),
            RollRecord(Player.HUMAN, Dice(4, 4)),
            RollRecord(Player.HUMAN, Dice(2, 2)), // streak of 3 human doubles
            RollRecord(Player.HUMAN, Dice(6, 1)),
            RollRecord(Player.HUMAN, Dice(1, 1)), // streak drops back to 1, best remains 3
        )
        val decisions = listOf(
            // Opening checker move is skipped.
            DecisionRecord(Player.HUMAN, DecisionKind.CHECKER, humanBar, CubeState(), listOf(0, 0), false, dice = Dice(6, 5), move = Move(listOf(Step(BAR, 20)))),
            // Bar attempt: entered (2 points closed -> (36-4)/36 = 32/36).
            DecisionRecord(Player.HUMAN, DecisionKind.CHECKER, humanBar, CubeState(), listOf(0, 0), false, dice = Dice(4, 3), move = Move(listOf(Step(BAR, 20)))),
            // Bar attempt: failed to enter (dance).
            DecisionRecord(Player.HUMAN, DecisionKind.CHECKER, humanBar, CubeState(), listOf(0, 0), false, dice = Dice(2, 1), move = null),
            // Closed-out bar: must NOT count as a bar entry attempt.
            DecisionRecord(Player.HUMAN, DecisionKind.CHECKER, humanClosed, CubeState(), listOf(0, 0), false, dice = Dice(6, 5), move = null),
            // Pure race double: counts in race rolls, race pips, race doubles.
            DecisionRecord(Player.HUMAN, DecisionKind.CHECKER, raceBoard, CubeState(), listOf(0, 0), false, dice = Dice(3, 3), move = Move(listOf(Step(4, 1)))),
            // Pure race non-double.
            DecisionRecord(Player.CPU, DecisionKind.CHECKER, raceBoard, CubeState(), listOf(0, 0), false, dice = Dice(6, 2), move = Move(listOf(Step(4, -1)))),
        )
        val state = GameState(decisions = decisions, rolls = rolls, result = GameResult(Player.HUMAN, WinType.SINGLE, 1))
        val dice = SummaryAnalytics.computeDiceStats(state)

        val you = dice[Player.HUMAN]
        val cpu = dice[Player.CPU]

        assertEquals(5, you.rolls) // opening 66 excluded
        assertEquals(4, you.doubles)
        assertEquals(3, you.longestDoubleStreak)
        assertEquals(20 + 16 + 8 + 7 + 4, you.pips)

        assertEquals(2, you.barAttempts)
        assertEquals(1, you.barEntered)
        assertEquals(0.5, you.barEntryRate!!, 1e-9)
        assertEquals(32.0 / 36.0, you.barExpectedRate!!, 1e-9)

        assertEquals(1, you.raceRolls)
        assertEquals(12, you.racePips)
        assertEquals(1, you.raceDoubles)
        assertEquals(1.0, you.raceDoublesRatio!!, 1e-9)

        assertEquals(1, cpu.rolls)
        assertEquals(1, cpu.raceRolls)
        assertEquals(8, cpu.racePips)
        assertEquals(0, cpu.raceDoubles)
    }

    @Test
    fun analyzeMatchAggregatesGamesProgressionAndElos() {
        val met = MatchEquityTable()
        val state1 = GameState(
            decisions = listOf(
                DecisionRecord(
                    player = Player.HUMAN,
                    kind = DecisionKind.CHECKER,
                    board = Board.INITIAL,
                    cube = CubeState(),
                    score = listOf(0, 0),
                    crawford = false,
                    dice = Dice(5, 3),
                    checker = checkerAnalysis(0.10f),
                    error = 0.020f,
                    counted = true,
                ),
            ),
            rolls = listOf(RollRecord(Player.HUMAN, Dice(5, 3), luck = 0.15f, opening = true, cube = 1)),
            result = GameResult(Player.HUMAN, WinType.SINGLE, 1),
        )
        val state2 = GameState(
            decisions = listOf(
                DecisionRecord(
                    player = Player.CPU,
                    kind = DecisionKind.CHECKER,
                    board = Board.INITIAL,
                    cube = CubeState(),
                    score = listOf(1, 0),
                    crawford = false,
                    dice = Dice(6, 4),
                    checker = checkerAnalysis(0.20f),
                    error = 0.040f,
                    counted = true,
                ),
            ),
            rolls = listOf(RollRecord(Player.CPU, Dice(6, 4), luck = -0.05f, opening = true, cube = 1)),
            result = GameResult(Player.CPU, WinType.GAMMON, 2),
        )

        val input1 = GameRecordInput(1, listOf(0, 0), Summaries.of(state1, 3), state1)
        val input2 = GameRecordInput(2, listOf(1, 0), Summaries.of(state2, 3), state2)

        val match = SummaryAnalytics.analyzeMatch(
            matchLength = 3,
            games = listOf(input1, input2),
            eloBefore = 1520.0,
            eloAfter = 1505.0,
            met = met,
        )

        assertEquals(2, match.games.size)
        assertEquals(listOf(1, 1), match.gamesWon)
        assertEquals(listOf(1, 2), match.scoreAfter)
        assertEquals(2, match.progression.size)
        assertEquals(listOf(0 to 1, 1 to 2), match.gameStartIndices)
        assertEquals(2, match.gamePerGame.size)
        assertEquals(listOf(1, 0), match.gamePerGame[1].scoreBefore)

        val expectedAdjSum = match.games[0].luckAdjusted!! + match.games[1].luckAdjusted!!
        assertEquals(expectedAdjSum, match.luckAdjustedSum!!, 1e-9)
        assertEquals((0.5 + expectedAdjSum).coerceIn(0.0, 1.0), match.humanLuckBasedMwc!!, 1e-9)
        assertEquals(1.0 - match.humanLuckBasedMwc!!, match.cpuLuckBasedMwc!!, 1e-9)
        assertEquals(1520.0, match.eloBefore!!, 1e-9)
        assertEquals(1505.0, match.eloAfter!!, 1e-9)
    }
}
