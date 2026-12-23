package com.boldblot.backgammonplyground.core

/**
 * How long a player needs to bear off, alone on the board: the average number of rolls with the best play for speed, worked out exactly
 * for any position with all the checkers left at home. The effective pip count follows from it: the pips an even race without waste would
 * need for as many rolls (49/6 a roll).
 */
object Bearoff {
    /** The average pips of a roll. */
    const val PIPS_A_ROLL = 49.0 / 6.0

    /** Average rolls by position, four bits a point; filled in as positions are asked for. */
    private val known = HashMap<Int, Double>().apply { put(0, 0.0) }

    private fun key(c: IntArray): Int {
        var k = 0
        for (i in 0..5) k = k or (c[i] shl (4 * i))
        return k
    }

    /** The checkers [p] has on the six points of the home board, the ace point first; null while one is elsewhere. */
    fun home(board: Board, p: Int): IntArray? {
        val c = IntArray(6) { board.count(p, it) }
        return c.takeIf { it.sum() == board.onBoard(p) }
    }

    /** The average number of rolls to bear off [c], the checkers on each home point. */
    @Synchronized
    fun rolls(c: IntArray): Double {
        require(c.size == 6 && c.all { it >= 0 } && c.sum() <= 15) { "not a home board: ${c.toList()}" }
        return mean(key(c))
    }

    /** The effective pip count of [p]; null unless all the checkers left are at home. */
    fun epc(board: Board, p: Int): Double? = home(board, p)?.let { rolls(it) * PIPS_A_ROLL }

    private fun mean(k: Int): Double {
        known[k]?.let { return it }
        var sum = 0.0
        for (a in 1..6) for (b in 1..a) sum += (if (a == b) 1 else 2) * best(k, a, b)
        return (1 + sum / 36).also { known[k] = it }
    }

    /** The fewest average rolls left after a play of [a] and [b] from [k]. */
    private fun best(k: Int, a: Int, b: Int): Double {
        val ends = HashSet<Int>()
        if (a == b) play(k, intArrayOf(a, a, a, a), 0, ends)
        else { play(k, intArrayOf(a, b), 0, ends); play(k, intArrayOf(b, a), 0, ends) }
        return ends.minOf(::mean)
    }

    /** Every position after playing [dice] from number [at] on; at home a die can always be played while a checker is left. */
    private fun play(k: Int, dice: IntArray, at: Int, ends: HashSet<Int>) {
        if (at == dice.size || k == 0) { ends.add(k); return }
        val d = dice[at]
        fun on(i: Int) = (k shr (4 * i)) and 15
        for (i in 5 downTo 0) {
            if (on(i) == 0) continue
            val without = k - (1 shl (4 * i))
            when {
                i >= d -> play(without + (1 shl (4 * (i - d))), dice, at + 1, ends)
                // Off: with the exact number, or with a larger one from the highest point.
                i == d - 1 || (i + 1..5).all { on(it) == 0 } -> play(without, dice, at + 1, ends)
            }
        }
    }
}
