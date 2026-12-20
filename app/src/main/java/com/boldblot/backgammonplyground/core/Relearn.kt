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

    /** Tallied answers for one quiz round. */
    data class RoundScore(
        val answered: Int = 0,
        val right: Int = 0,
        val neutral: Int = 0,
        val repeats: Int = 0,
    ) {
        val missed: Int get() = answered - right - neutral
    }

    /**
     * Adds one answer for [positionId] to [score].
     *
     * When [countRepeats] is false, only the first answer to a position not yet in [seen] counts in the round score;
     * later answers to it in the same round are recorded in [RoundScore.repeats] as practice.
     */
    fun recordInScore(
        score: RoundScore,
        seen: Set<Long>,
        positionId: Long,
        right: Boolean,
        neutral: Boolean,
        countRepeats: Boolean,
    ): RoundScore = if (!countRepeats && positionId in seen) {
        score.copy(repeats = score.repeats + 1)
    } else {
        score.copy(
            answered = score.answered + 1,
            right = score.right + if (right) 1 else 0,
            neutral = score.neutral + if (neutral) 1 else 0,
        )
    }
}
