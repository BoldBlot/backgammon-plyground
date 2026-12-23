package com.boldblot.backgammonplyground.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** A match length, the points won by each player ([Player.HUMAN], [Player.CPU]) and whether this is the Crawford game. */
@Serializable
data class ScoreSetup(val length: Int = 0, val score: List<Int> = listOf(0, 0), val crawford: Boolean = false) {
    /** "3-away 5-away", or with [away] false "7: 4-2"; the bottom player first, " Cr" in the Crawford game. */
    fun label(away: Boolean): String {
        if (length == 0) return "Unlimited"
        val text = if (away) "${length - score[0]}-away ${length - score[1]}-away" else "$length: ${score[0]}-${score[1]}"
        return if (crawford) "$text Cr" else text
    }

    val valid: Boolean get() = score.size == 2 && length in 0..MAX_LENGTH && score.all { if (length == 0) it == 0 else it in 0 until length }

    companion object {
        const val MAX_LENGTH = 25
    }
}

/** The quick scores as eXtreme Gammon letters them. The gammon scores are the post-Crawford ones, for the player on roll. */
enum class QuickScore(val letter: String, val tooltip: String) {
    UNLIMITED("U", "Unlimited (money) game"),
    DMP("D", "Double match point: both 1-away"),
    GAMMON_SAVE("S", "Gammon save: the player on roll 1-away, the opponent 2-away, post-Crawford"),
    GAMMON_GO("G", "Gammon go: the player on roll 2-away, the opponent 1-away, post-Crawford");

    /** The score with [onRoll] on roll, in a match as long as [length] (7 points when that is money or under 2). */
    fun setup(length: Int, onRoll: Int): ScoreSetup {
        if (this == UNLIMITED) return ScoreSetup()
        val n = if (length < 2) DEFAULT_LENGTH else length
        val (mine, theirs) = when (this) {
            GAMMON_SAVE -> 1 to 2
            GAMMON_GO -> 2 to 1
            else -> 1 to 1
        }
        val score = MutableList(2) { n - theirs }
        score[onRoll] = n - mine
        return ScoreSetup(n, score, crawford = false)
    }

    companion object {
        private const val DEFAULT_LENGTH = 7
    }
}

/** The saved scores, kept as one setting. */
object FavouriteScores {
    const val MAX = 8

    private val json = Json { ignoreUnknownKeys = true }

    /** The scores of [text]; what can't be read is left out. */
    fun decode(text: String): List<ScoreSetup> =
        runCatching { json.decodeFromString<List<ScoreSetup>>(text) }.getOrDefault(emptyList()).filter { it.valid }.distinct().take(MAX)

    fun encode(scores: List<ScoreSetup>): String = json.encodeToString(scores.take(MAX))

    /** [scores] with [new] at the end; unchanged when it is there already or there is no room. */
    fun add(scores: List<ScoreSetup>, new: ScoreSetup): List<ScoreSetup> = if (new in scores || scores.size >= MAX) scores else scores + new
}
