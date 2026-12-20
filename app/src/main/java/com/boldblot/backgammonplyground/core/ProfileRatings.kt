package com.boldblot.backgammonplyground.core

/** Minimal match record needed to replay FIBS ratings across all players. */
data class RatingMatch(
    val id: Long,
    val playedAt: Long,
    val length: Int,
    val winner: Int?,
    val cpuLevel: String,
    val imported: Boolean,
)

/** Replayed rating state for one player profile. */
data class ProfileRating(
    val rating: Double,
    val experience: Int,
    val history: List<Pair<Long, Double>>,
)

/**
 * Replays FIBS ratings for all human profiles together across every finished match with a winner.
 * Computer opponents keep their fixed rating and are not updated; money sessions and unfinished matches are skipped.
 */
object ProfileRatings {
    private class State(
        var rating: Double = Elo.START,
        var experience: Int = 0,
        val history: MutableList<Pair<Long, Double>> = mutableListOf(),
    )

    fun replay(
        matches: List<RatingMatch>,
        profiles: List<PlayerProfile>,
        playerName: String,
    ): Map<String, ProfileRating> {
        val ordered = matches
            .filter { it.length > 0 && (it.winner == Player.HUMAN || it.winner == Player.CPU) }
            .sortedWith(compareBy<RatingMatch> { it.playedAt }.thenBy { it.id })
        val states = LinkedHashMap<String, State>()
        val meName = playerName.trim().ifEmpty { "Player" }
        for (m in ordered) {
            val (s0, s1) = Profiles.sides(m.cpuLevel, m.imported, meName)
            val p0 = s0?.let { Profiles.profileOf(it, profiles, meName) }
            val p1 = s1?.let { Profiles.profileOf(it, profiles, meName) }
            if (p0 != null && p1 != null && p0.id == p1.id) continue
            val st0 = p0?.let { states.getOrPut(it.id) { State() } }
            val st1 = p1?.let { states.getOrPut(it.id) { State() } }
            val r0 = st0?.rating ?: Opponent.rating(m.cpuLevel)
            val r1 = st1?.rating ?: Opponent.rating(m.cpuLevel)
            val e0 = st0?.experience ?: 0
            val e1 = st1?.experience ?: 0
            if (st0 != null) {
                st0.rating = Elo.update(r0, e0, r1, m.length, won = m.winner == Player.HUMAN)
                st0.experience += m.length
                st0.history += m.playedAt to st0.rating
            }
            if (st1 != null) {
                st1.rating = Elo.update(r1, e1, r0, m.length, won = m.winner == Player.CPU)
                st1.experience += m.length
                st1.history += m.playedAt to st1.rating
            }
        }
        return states.mapValues { (_, s) -> ProfileRating(s.rating, s.experience, s.history) }
    }
}
