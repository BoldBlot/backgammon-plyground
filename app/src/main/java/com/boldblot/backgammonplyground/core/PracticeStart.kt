package com.boldblot.backgammonplyground.core

/** A game against the computer from [position], the player at the bottom ([Player.HUMAN]); one game, outside the statistics. */
data class PracticeStart(val position: PositionSetup, val level: CpuLevel, val mistakes: MistakeRate?, val engine: EngineKind) {

    val rules: MatchRules
        get() = MatchRules(
            length = position.matchLength, useCube = true, jacoby = position.matchLength == 0 && position.jacoby, crawford = true,
            beavers = false, raccoons = false, autoDoubles = 0,
        )

    /** The match as it stands when the game starts, stored as [id]. */
    fun match(id: Long): MatchState {
        val p = position
        val dice = p.dice
        // The computer has doubled and waits for the answer. A double of the player's own is not made yet.
        val offered = p.doubled && p.onRoll == Player.CPU
        val game = GameState(
            board = p.board, start = p.board, turn = p.onRoll, cube = p.cube, crawford = p.matchLength > 0 && p.crawford,
            phase = if (offered) Phase.DOUBLED else if (dice != null) Phase.MOVING else Phase.PRE_ROLL,
            dice = dice.takeIf { !offered },
            rolls = if (dice != null && !offered) listOf(RollRecord(p.onRoll, dice, cube = p.cube.value)) else emptyList(),
        )
        val afterCrawford = p.matchLength > 0 && !p.crawford && p.score.any { it == p.matchLength - 1 }
        return MatchState(
            id = id, rules = rules, cpuLevel = level, mistakes = mistakes.takeIf { level == CpuLevel.MISTAKES }, engine = engine,
            score = if (p.matchLength > 0) p.score else listOf(0, 0), crawfordDone = afterCrawford || game.crawford, game = game,
        )
    }

    companion object {
        /** Who decides in [p]: the player on roll, or the one who has been doubled. */
        fun decider(p: PositionSetup): Int = if (p.doubled) Player.other(p.onRoll) else p.onRoll

        /** [p] seen by [player], who comes to the bottom. */
        fun seenBy(p: PositionSetup, player: Int): PositionSetup = if (player == Player.HUMAN) p else p.copy(
            board = p.board.swapped(), onRoll = Player.other(p.onRoll), score = p.score.reversed(),
            cube = if (p.cube.owner >= 0) p.cube.copy(owner = Player.other(p.cube.owner)) else p.cube,
        )

        /** Why no game can start from [p]; null when it can. */
        fun problem(p: PositionSetup): String? = when {
            p.board.onBoard(Player.HUMAN) == 0 || p.board.onBoard(Player.CPU) == 0 -> "The game is over in this position."
            else -> null
        }
    }
}
