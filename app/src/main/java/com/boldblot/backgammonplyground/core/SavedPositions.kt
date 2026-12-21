package com.boldblot.backgammonplyground.core

import kotlinx.serialization.Serializable

/**
 * A position kept in My positions, as the player who decides faces it: they are [Player.HUMAN]
 * (XG's X, at the bottom). A checker play has dice; a cube decision has none, and with [doubled]
 * the opponent has doubled (take or pass). [setup] holds the rest (cube, score, rules).
 */
data class StudyPosition(val setup: PositionSetup, val doubled: Boolean, val beavers: Boolean) {
    val board: Board get() = setup.board
    val dice: Dice? get() = setup.dice
    val isChecker: Boolean get() = setup.dice != null

    /** The cube context of the decision: the doubler's for a take or pass, as the analysis sees it. */
    fun ctx(): CubeContext = CubeContext(
        matchLength = setup.matchLength, score = setup.score, crawford = setup.crawford, jacoby = setup.jacoby,
        cube = setup.cube, onRoll = setup.onRoll,
    )

    /** The XGID it is stored and exported as ([doubled]: the doubler's cube decision, without dice). */
    val xgid: String get() = PositionIds.toXgid(setup.copy(doubled = false))

    companion object {
        /** A position as stored ([xgid] with the player who decides as X; [doubled]: O has doubled). */
        fun stored(xgid: String, doubled: Boolean, beavers: Boolean): StudyPosition =
            StudyPosition(PositionIds.parse(xgid).copy(doubled = false), doubled, beavers)

        /** A position from an XGID or GNU ID, turned so that the player who decides is at the bottom. */
        fun parse(text: String, beavers: Boolean = false): StudyPosition {
            val s = PositionIds.parse(text)
            // With a double on offer the player to answer it decides; otherwise the player on roll.
            val decider = if (s.doubled) Player.other(s.onRoll) else s.onRoll
            return StudyPosition(turned(s, decider).copy(doubled = false), s.doubled, beavers)
        }

        /** The decision [d] of a game ([matchLength], [jacoby]), turned so that its player is at the bottom. */
        fun of(d: DecisionRecord, matchLength: Int, jacoby: Boolean): StudyPosition? {
            val doubled = when (d.kind) {
                DecisionKind.CHECKER -> false
                DecisionKind.DOUBLE, DecisionKind.NO_DOUBLE -> false
                DecisionKind.TAKE, DecisionKind.PASS, DecisionKind.BEAVER -> true
                else -> return null
            }
            if (d.kind == DecisionKind.CHECKER && d.dice == null) return null
            val onRoll = if (doubled) Player.other(d.player) else d.player
            val s = PositionSetup(
                board = d.board, onRoll = onRoll, dice = d.dice.takeIf { d.kind == DecisionKind.CHECKER },
                cube = d.cube, matchLength = matchLength, score = d.score, crawford = d.crawford, jacoby = jacoby,
                format = "XGID",
            )
            return StudyPosition(turned(s, d.player), doubled, d.beavers)
        }

        /**
         * The position of match [m] as it stands, for the player who decides (the one answering a
         * double, otherwise the one on roll); null when there is no decision (between games, a beaver).
         */
        fun current(m: MatchState): StudyPosition? {
            val g = m.game
            val doubled = g.phase == Phase.DOUBLED
            if (g.phase != Phase.MOVING && g.phase != Phase.PRE_ROLL && !doubled) return null
            if (g.phase == Phase.MOVING && g.dice == null) return null
            val s = PositionSetup(
                board = g.board, onRoll = g.turn, dice = g.dice.takeIf { g.phase == Phase.MOVING },
                cube = g.cube, matchLength = m.rules.length, score = m.score, crawford = g.crawford, jacoby = m.rules.jacoby,
                format = "XGID",
            )
            return StudyPosition(turned(s, if (doubled) g.responder else g.turn), doubled, m.rules.beaversAllowed)
        }

        /** [s] with [decider]'s checkers at the bottom (sides, score and cube exchanged if needed). */
        fun turned(s: PositionSetup, decider: Int): PositionSetup {
            if (decider == Player.HUMAN) return s
            val b = s.board
            return s.copy(
                board = Board.fromSides(IntArray(25) { b.count(Player.CPU, it) }, IntArray(25) { b.count(Player.HUMAN, it) }),
                onRoll = Player.other(s.onRoll),
                score = s.score.reversed(),
                cube = if (s.cube.owner == -1) s.cube else s.cube.copy(owner = Player.other(s.cube.owner)),
            )
        }
    }
}

/** The [PositionAnalysis.label] that marks the game's own analysis; shown, it gives way to the engine's name. */
const val GAME_ANALYSIS_LABEL = "Game analysis"

/** A saved position's analysis: a checker play's candidates, or the cube decision (the doubler's view). */
@Serializable
data class PositionAnalysis(
    val checker: CheckerAnalysis? = null,
    val cube: CubeEval? = null,
    /** "PureTD 3-ply" and the like. */
    val label: String = "",
) {
    /** Made by a search that has changed since: analyzed again the next time the quiz shows it. */
    val obsolete: Boolean get() = checker?.obsolete == true || cube?.obsolete == true

    /** Marked obsolete (what was read from another program's file stays as it is); null when nothing changed. */
    fun markedObsolete(): PositionAnalysis? = copy(checker = checker?.markedObsolete(), cube = cube?.markedObsolete()).takeIf { it != this }

    /** Made with Fast search ([CubeEval.prefilter], [CheckerAnalysis.prefilter]); one read from another program's file never is. */
    private val prefiltered: Boolean get() = checker?.let { it.prefilter && !it.imported } == true || cube?.let { it.prefilter && !it.imported } == true

    /** The label as shown: [label] (or the analysis's own), [PREFILTER_LABEL] after it when marked and a stored label lacks it, " (obsolete)" last. */
    val shownLabel: String get() = label.takeUnless { it.isBlank() || it == GAME_ANALYSIS_LABEL }.orEmpty().ifEmpty { checker?.label ?: cube?.label ?: label }.let { l ->
        val tail = if (l.endsWith(OBSOLETE)) OBSOLETE else ""
        val head = l.removeSuffix(tail)
        val shown = if (prefiltered && head.isNotBlank() && PREFILTER_LABEL !in head) head + PREFILTER_LABEL + tail else l
        if (obsolete && shown.isNotBlank() && !shown.endsWith(OBSOLETE)) shown + OBSOLETE else shown
    }

    /**
     * With the engine (and the cube's depth) that [label] names filled in where the analysis itself
     * does not record them (saved before 0.7.11), and [label] filled in from the analysis when blank.
     */
    fun withRecordedEngine(): PositionAnalysis {
        val named = EngineKind.entries.firstOrNull { label.startsWith(it.label + " ") }?.label
        val depth = Regex("""(\d)-ply""").find(label)?.groupValues?.get(1)?.toInt()?.let { Depth(it).code }
        val c = checker?.let { if (it.engine == null && named != null) it.copy(engine = named) else it }
        val e = cube?.let { if (it.engine == null && named != null) it.copy(engine = named, plies = it.plies ?: depth) else it }
        return copy(checker = c, cube = e, label = label.ifBlank { c?.label ?: e?.label ?: "" })
    }
}

/** The player's own right answer for a saved position: a play, or a cube action. */
@Serializable
data class MyAnswer(
    val move: Move? = null,
    /** DOUBLE or NO_DOUBLE (the player is on roll), TAKE, PASS or BEAVER (the player was doubled). */
    val cube: DecisionKind? = null,
    /** With [cube] DOUBLE: the answer expected, TAKE or PASS ("Double, take"); null for the double alone (older answers, games). */
    val expect: DecisionKind? = null,
    /** A timed quiz ran out before the answer (0.10.22): no play or cube action, counted as missed. */
    val timedOut: Boolean = false,
    /** A repeat of the same card within a quiz round; omitted when false, skipped by statistics when repeats are not counted. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val repeat: Boolean = false,
) {
    companion object {
        /**
         * What was played in decision [d] (its player at the bottom): the first try when the decision
         * was tried again, as the blunder list counts it. Null for a raccoon decision.
         */
        fun played(d: DecisionRecord): MyAnswer? {
            val kind = d.firstTry?.kind ?: d.kind
            return when (kind) {
                DecisionKind.CHECKER -> (d.firstTry?.move ?: d.move)?.let { MyAnswer(move = it) }
                DecisionKind.DOUBLE, DecisionKind.NO_DOUBLE, DecisionKind.TAKE, DecisionKind.PASS, DecisionKind.BEAVER -> MyAnswer(cube = kind)
                else -> null
            }
        }
    }
}
