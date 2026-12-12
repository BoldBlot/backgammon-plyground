package com.boldblot.backgammonplyground.core

import kotlin.math.abs

/**
 * Snowie's mark for an illegal play in a match file, which GNU Backgammon reads and writes and XG's exports can
 * carry: "42: Illegal play (…)". Instead of the play it gives the whole board after it, as the 40 fields of a
 * Snowie position, separated by ";": field 4 says whose checkers are the positive ones (0 = the left column),
 * fields 13..36 are that side's points 1..24 (negative: the other side's) and fields 12 and 37 the two bars.
 */
object SnowieIllegalPlay {

    /** The mark, with the 40 fields as group 1. Player names (fields 5 and 6) may hold anything but ";". */
    val mark = Regex("""illegal\s+play\s*\(((?:[^;]*;){39}[^;)]*)[^)]*\)""", RegexOption.IGNORE_CASE)

    /** The board a mark gives: [points] as written (1..24 of the positive side), and the two bar fields. */
    class Position(val column: Int, val points: IntArray, val bar12: Int, val bar37: Int)

    fun position(fields: String): Position? {
        val f = fields.split(';').map { it.trim() }
        if (f.size < 40) return null
        fun int(i: Int) = f[i].toIntOrNull()?.takeIf { abs(it) <= CHECKERS_PER_SIDE }
        val column = int(4)?.takeIf { it == 0 || it == 1 } ?: return null
        val points = IntArray(24) { int(13 + it) ?: return null }
        return Position(column, points, int(12) ?: return null, int(37) ?: return null)
    }

    /**
     * The board after the play, [mover] having played from [before]; [positive] is the player of [Position.column].
     * Writers do not agree on which bar field is whose, so the reading taken is the one a turn can produce: the
     * other player's checkers stay where they were or go to the bar, and the mover gains none. Where no reading
     * does (a board edited by hand), the first one, as documented.
     */
    fun board(p: Position, before: Board, mover: Int, positive: Int): Board {
        val readings = listOf(positive, Player.other(positive)).flatMap { side ->
            listOfNotNull(build(p, side, abs(p.bar12), abs(p.bar37)), build(p, side, abs(p.bar37), abs(p.bar12)))
        }
        val other = Player.other(mover)
        return readings.firstOrNull { after ->
            after.onBoard(other) == before.onBoard(other) && after.onBoard(mover) <= before.onBoard(mover) &&
                (0..23).all { after.count(other, it) <= before.count(other, it) }
        } ?: readings.firstOrNull() ?: throw MatImport.FormatException("an illegal play with an impossible board.")
    }

    private fun build(p: Position, side: Int, bar: Int, otherBar: Int): Board? {
        val mine = IntArray(25)
        val theirs = IntArray(25)
        for (i in 0..23) {
            val n = p.points[i]
            if (n > 0) mine[i] = n else if (n < 0) theirs[23 - i] = -n
        }
        mine[BAR] = bar
        theirs[BAR] = otherBar
        if (mine.sum() > CHECKERS_PER_SIDE || theirs.sum() > CHECKERS_PER_SIDE) return null
        return if (side == Player.HUMAN) Board.fromSides(mine, theirs) else Board.fromSides(theirs, mine)
    }

    /**
     * The checker steps that take [before] to [after], for showing a play the file gives only as a board: the
     * mover's checkers that left, paired highest first with where they arrived (or off), through any point where
     * an opponent's checker was hit on the way.
     */
    fun steps(before: Board, after: Board, mover: Int): List<LooseStep> {
        val left = mutableListOf<Int>()
        val arrived = mutableListOf<Int>()
        for (i in BAR downTo 0) {
            val d = after.count(mover, i) - before.count(mover, i)
            repeat(-d) { left += i }
            if (i < BAR) repeat(d) { arrived += i }
        }
        val to = arrived + List((left.size - arrived.size).coerceAtLeast(0)) { OFF }
        val steps = left.zip(to).map { (a, b) -> LooseStep(a, b) }.toMutableList()
        val other = Player.other(mover)
        for (i in 0..23) {
            val at = 23 - i
            if (after.count(other, i) >= before.count(other, i) || at in arrived) continue
            val k = steps.indexOfFirst { it.from > at && it.to < at }
            if (k < 0) continue
            val s = steps[k]
            steps[k] = LooseStep(s.from, at)
            steps.add(k + 1, LooseStep(at, s.to))
        }
        return steps
    }

    /** The mark's text for [after], the board [d]'s play left, with the mover's column as the positive side. */
    fun write(d: DecisionRecord, after: Board, column: Int, rules: MatchRules): String {
        val mover = d.player
        val other = Player.other(mover)
        val owner = when (d.cube.owner) {
            -1 -> 0
            mover -> 1
            else -> -1
        }
        val points = (0..23).map { i -> after.count(mover, i).takeIf { it > 0 } ?: -after.count(other, 23 - i) }
        val fields = listOf(
            rules.length, if (rules.isMoney && rules.jacoby) 1 else 0, 0, if (rules.isMoney) 1 else 0, column,
            "Player 1", "Player 2", if (d.crawford) 1 else 0, d.score.getOrElse(mover) { 0 }, d.score.getOrElse(other) { 0 },
            d.cube.value, owner, after.bar(mover),
        ) + points + listOf(after.bar(other), d.dice?.d1 ?: 0, d.dice?.d2 ?: 0)
        return "Illegal play (" + fields.joinToString("") { "$it;" } + ")"
    }
}
