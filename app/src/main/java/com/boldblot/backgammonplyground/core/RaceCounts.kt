package com.boldblot.backgammonplyground.core

/** What one race formula says for the player on roll. */
data class RaceVerdict(
    val name: String,
    /** The counts compared: the player on roll's and the opponent's, after the formula's adjustments. */
    val roller: Int,
    val opponent: Int,
    /** Offer the first double (cube in the middle). */
    val double: Boolean,
    /** Offer a redouble (the cube is theirs to turn again). */
    val redouble: Boolean,
    /** The opponent should take. */
    val take: Boolean,
)

/**
 * The classic pure-race cube formulas: Keith (Tom Keith, 2004), Thorp (as given by Robertie: the 10% only over 30) and
 * Walter Trice's point of last take. All are estimates for money-like decisions in races without contact.
 */
object RaceCounts {

    /** Null unless the position is a race with checkers of both sides still on the board. */
    fun of(board: Board, onRoll: Int): List<RaceVerdict>? {
        val other = Player.other(onRoll)
        if (!board.isRace() || board.onBoard(onRoll) == 0 || board.onBoard(other) == 0) return null
        return listOf(keith(board, onRoll), thorp(board, onRoll), trice(board, onRoll))
    }

    private fun keithCount(board: Board, p: Int): Int {
        var n = board.pipCount(p)
        n += 2 * maxOf(0, board.count(p, 0) - 1)
        n += maxOf(0, board.count(p, 1) - 1)
        n += maxOf(0, board.count(p, 2) - 3)
        for (i in 3..5) if (board.count(p, i) == 0) n++
        return n
    }

    fun keith(board: Board, onRoll: Int): RaceVerdict {
        val mine = keithCount(board, onRoll).let { it + it / 7 }
        val theirs = keithCount(board, Player.other(onRoll))
        val d = mine - theirs
        return RaceVerdict("Keith", mine, theirs, double = d <= 4, redouble = d <= 3, take = d >= 2)
    }

    private fun thorpCount(board: Board, p: Int): Int =
        board.pipCount(p) + 2 * board.onBoard(p) + board.count(p, 0) - (0..5).count { board.count(p, it) > 0 }

    fun thorp(board: Board, onRoll: Int): RaceVerdict {
        val basic = thorpCount(board, onRoll)
        val mine = if (basic > 30) basic + basic / 10 else basic
        val theirs = thorpCount(board, Player.other(onRoll))
        return RaceVerdict("Thorp", mine, theirs, double = mine <= theirs + 2, redouble = mine <= theirs + 1, take = theirs - mine <= 2)
    }

    /** The largest pip lead (at [leader] pips) the trailer can still take. */
    fun triceLastTake(leader: Int): Int =
        if (leader > 62) leader / 10 + 2 else Math.floorDiv(leader - 5, 7)

    fun trice(board: Board, onRoll: Int): RaceVerdict {
        val mine = board.pipCount(onRoll)
        val theirs = board.pipCount(Player.other(onRoll))
        val lead = theirs - mine
        val last = triceLastTake(mine)
        return RaceVerdict("Trice", mine, theirs, double = lead >= last - 3, redouble = lead >= last - 2, take = lead <= last)
    }
}
