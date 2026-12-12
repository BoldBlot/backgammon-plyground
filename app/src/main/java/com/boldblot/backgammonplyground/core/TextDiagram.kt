package com.boldblot.backgammonplyground.core

/**
 * A position as a text picture, for messages and forums (to be shown in a fixed-width font): X is the bottom
 * player, moving from the top right to home at the bottom right, O the other. The XGID follows under it.
 */
object TextDiagram {

    fun of(xgid: String): String {
        val s = PositionIds.parse(xgid)
        return of(s, PositionIds.toXgid(s))
    }

    fun of(s: PositionSetup, xgid: String): String {
        val b = s.board
        // X's point p (1..24): positive for X's checkers, negative for O's.
        fun at(p: Int): Int {
            val x = b.count(Player.HUMAN, p - 1)
            return if (x > 0) x else -b.count(Player.CPU, 24 - p)
        }

        /** The cell of a stack of [n] checkers ([mark]) in row [row] (0 = at the board's edge); the fifth row shows the count. */
        fun cell(n: Int, mark: Char, row: Int): String = when {
            row >= n -> "   "
            row == ROWS - 1 && n > ROWS -> n.toString().padStart(2).padEnd(3)
            else -> " $mark "
        }

        fun point(p: Int, row: Int): String {
            val n = at(p)
            return cell(kotlin.math.abs(n), if (n > 0) 'X' else 'O', row)
        }

        val out = StringBuilder()
        out.appendLine(" +13-14-15-16-17-18------19-20-21-22-23-24-+")
        for (row in 0 until ROWS) {
            out.append(" |")
            for (p in 13..18) out.append(point(p, row))
            // The bar: X's checkers there in the upper half (they come back in at the top).
            out.append('|').append(cell(b.bar(Player.HUMAN), 'X', row)).append('|')
            for (p in 19..24) out.append(point(p, row))
            out.appendLine("|")
        }
        out.appendLine(" |                  |BAR|                  |")
        for (row in ROWS - 1 downTo 0) {
            out.append(" |")
            for (p in 12 downTo 7) out.append(point(p, row))
            out.append('|').append(cell(b.bar(Player.CPU), 'O', row)).append('|')
            for (p in 6 downTo 1) out.append(point(p, row))
            out.appendLine("|")
        }
        out.appendLine(" +12-11-10--9--8--7-------6--5--4--3--2--1-+")
        fun side(p: Int) = "${b.pipCount(p)} pips" + if (b.off(p) > 0) ", ${b.off(p)} off" else ""
        out.appendLine("X: ${side(Player.HUMAN)}    O: ${side(Player.CPU)}")
        val cube = when {
            s.cube.value == 1 -> "Cube 1"
            s.cube.centred -> "Cube ${s.cube.value} (centred)"
            else -> "Cube ${s.cube.value} (${if (s.cube.owner == Player.HUMAN) "X" else "O"})"
        }
        val game = if (s.matchLength > 0) {
            "Match to ${s.matchLength}: X ${s.score[Player.HUMAN]}, O ${s.score[Player.CPU]}" + if (s.crawford) ", Crawford" else ""
        } else "Money game" + if (s.jacoby) ", Jacoby" else ""
        out.appendLine("$game · $cube")
        val mark = if (s.onRoll == Player.HUMAN) "X" else "O"
        out.appendLine(
            when {
                s.doubled -> "$mark doubles"
                s.dice != null -> "$mark to play ${s.dice.d1}${s.dice.d2}"
                else -> "$mark on roll"
            },
        )
        out.append(xgid)
        return out.toString()
    }

    private const val ROWS = 5
}
