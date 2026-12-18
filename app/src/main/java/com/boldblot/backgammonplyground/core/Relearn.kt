package com.boldblot.backgammonplyground.core

/** Bringing a missed position back in the same quiz round (0.11.1); pure, so it can be tested. */
object Relearn {
    /** How many cards come before a missed one returns. */
    const val GAP = 3

    /** How many times a position is brought back in one quiz session. */
    const val MAX_TRIES = 3

    /** [queue] (the cards still to ask) with [card] put back after [gap] of them, or last when fewer are left. */
    fun <T> reinsert(queue: List<T>, card: T, gap: Int = GAP): List<T> {
        val at = gap.coerceIn(0, queue.size)
        return queue.take(at) + card + queue.drop(at)
    }
}
