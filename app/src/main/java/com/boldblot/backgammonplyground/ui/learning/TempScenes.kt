package com.boldblot.backgammonplyground.ui.learning

import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.CubeState
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.Dice
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.core.Player

/** Who rolls, as a title says it; [names] false when the two sides are not "you" and the computer (a watched match). */
private fun rolls(roller: Int, names: Boolean) = when {
    !names -> "the other side rolls"
    roller == Player.HUMAN -> "you roll"
    else -> "Computer rolls"
}

/** The map's "before the roll" of a position. */
fun beforeScene(board: Board, ctx: CubeContext, rolled: Dice? = null, current: Boolean = false, names: Boolean = true) = TempScene(
    board, ctx,
    when {
        !names -> "before the roll"
        ctx.onRoll == Player.HUMAN -> "before your roll"
        else -> "before the Computer's roll"
    },
    rolled, current,
)

/** The map's "after the move": [move] played from [board] by [ctx].onRoll, the other side to roll. */
fun afterScene(board: Board, ctx: CubeContext, move: Move, current: Boolean = false, names: Boolean = true): TempScene {
    val mover = ctx.onRoll
    val roller = Player.other(mover)
    val play = if (move.isEmpty) "no move" else MoveNotation.format(board, mover, move)
    return TempScene(board.applyMove(mover, move), ctx.copy(onRoll = roller), "after $play · ${rolls(roller, names)}", current = current)
}

/** The cube context of a recorded decision: the doubler is on roll at a take or pass. */
fun decisionContext(d: DecisionRecord, matchLength: Int, jacoby: Boolean): CubeContext {
    val answer = d.kind == DecisionKind.TAKE || d.kind == DecisionKind.PASS || d.kind == DecisionKind.BEAVER
    val onRoll = if (answer) Player.other(d.player) else d.player
    return CubeContext(matchLength, d.score, d.crawford, jacoby, if (d.crawford) CubeState() else d.cube, onRoll)
}
