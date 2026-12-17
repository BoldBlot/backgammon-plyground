package com.boldblot.backgammonplyground.core

/** Which rolls let a player hit, by the rules alone (no engine): "Mark the rolls that hit". */
object HitRolls {
    /** The rolls with which [player] can hit on [board], each with the legal play that hits the most checkers. */
    fun of(board: Board, player: Int): Map<Dice, Move> {
        val opp = Player.other(player)
        val out = LinkedHashMap<Dice, Move>()
        for (d in Rolls.ALL) {
            var most = board.bar(opp)
            for (m in MoveGenerator.legalMoves(board, player, d.d1, d.d2)) {
                val hit = board.applyMove(player, m).bar(opp)
                if (hit > most) {
                    most = hit
                    out[d] = m
                }
            }
        }
        return out
    }

    /** How many of the 36 throws make one of [rolls]. */
    fun throws(rolls: Collection<Dice>): Int = rolls.sumOf { Rolls.ways(it) }

    /** The marks against the rolls that hit, counted by roll (3-1 is one roll). */
    fun score(marked: Set<Dice>, hits: Set<Dice>): PracticeScore = PracticeScore(
        found = hits.count { it in marked }, total = hits.size,
        missed = Rolls.ALL.filter { it in hits && it !in marked },
        wrong = Rolls.ALL.filter { it in marked && it !in hits },
    )
}
