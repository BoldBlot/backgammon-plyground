package com.boldblot.backgammonplyground.data.sync

import com.boldblot.backgammonplyground.data.BlunderEntity
import com.boldblot.backgammonplyground.data.CategoryEntity
import com.boldblot.backgammonplyground.data.GameEntity
import com.boldblot.backgammonplyground.data.MatchEntity
import com.boldblot.backgammonplyground.data.PositionEntity
import com.boldblot.backgammonplyground.data.PositionSetEntity
import com.boldblot.backgammonplyground.data.QuizAnswerEntity
import com.boldblot.backgammonplyground.data.SetPositionEntity
import kotlinx.serialization.Serializable

/** The protocol both apps must share; a different number stops the session ("update PlyGround"). */
const val SYNC_PROTOCOL = 1

@Serializable
data class Hello(val protocol: Int = SYNC_PROTOCOL, val deviceId: String, val name: String, val appVersion: String, val now: Long)

@Serializable
data class Ref(val kind: String, val uid: String)

/** One row (or the trace of a deleted one) as the other device first hears of it. */
@Serializable
data class RowInfo(
    val kind: String,
    val uid: String,
    /** False: only its deletion (or this device's dropping of it) is known. */
    val live: Boolean = true,
    val times: Map<String, Long> = emptyMap(),
    /** What it is, apart from its ID: pairs rows made independently on both devices (""= never paired). */
    val key: String = "",
) {
    val ref: Ref get() = Ref(kind, uid)

    /** The last change to a row that is there. */
    val latest: Long get() = times.entries.filter { it.key != Field.DELETED && it.key != Field.DROPPED }.maxOfOrNull { it.value } ?: 0L
}

/** The player's own labels, board designs and player profiles: synced inside the manifest. */
@Serializable
data class Prefs(
    val labels: List<String> = emptyList(),
    val labelsAt: Long = 0,
    /** One board design as JSON per slot; null = empty. */
    val boards: List<String?> = emptyList(),
    val boardsAt: Long = 0,
    /** One player profile as JSON per entry (tombstones included). */
    val profiles: List<String> = emptyList(),
    val profilesAt: Long = 0,
)

@Serializable
data class Manifest(val rows: List<RowInfo>, val prefs: Prefs = Prefs())

/** A whole row. [parent] is the ID of the row it belongs to (a game's or error's match, a quiz answer's position). */
@Serializable
data class RowData(
    val kind: String,
    val uid: String,
    val times: Map<String, Long> = emptyMap(),
    val parent: String = "",
    /** A quiz answer's [parent] is a set position, not a position of My positions. */
    val parentIsSetPosition: Boolean = false,
    val match: MatchEntity? = null,
    val game: GameEntity? = null,
    val blunder: BlunderEntity? = null,
    val category: CategoryEntity? = null,
    val position: PositionEntity? = null,
    val set: PositionSetEntity? = null,
    val setPosition: SetPositionEntity? = null,
    val answer: QuizAnswerEntity? = null,
)

/** The [SyncTimeEntity.field] of the note on decision [index] of a game: each note has a time of its own. */
fun noteField(index: Int) = "$NOTE_FIELD$index"
private const val NOTE_FIELD = "note:"

/** The decision whose note [field] is about; null for any other field. */
fun notedDecision(field: String): Int? = if (field.startsWith(NOTE_FIELD)) field.removePrefix(NOTE_FIELD).toIntOrNull() else null

/** A game's notes here ([mine]) with those of the other device ([theirs]) at the decisions where its note, or its removal, is the [newer] one. */
fun mergedNotes(mine: Map<Int, String>, theirs: Map<Int, String>, newer: Set<Int>): Map<Int, String> =
    (mine - newer) + theirs.filterKeys { it in newer }

@Serializable
data class Wants(val refs: List<Ref>)

@Serializable
data class Chunk(val rows: List<RowData>, val last: Boolean)

/** What a sync did on one device. */
@Serializable
data class SyncSummary(
    /** Kind to the number of rows added, changed and removed. */
    val added: Map<String, Int> = emptyMap(),
    val changed: Map<String, Int> = emptyMap(),
    val removed: Map<String, Int> = emptyMap(),
    /** The player chose not to apply anything on this device. */
    val cancelled: Boolean = false,
) {
    val isEmpty: Boolean get() = added.isEmpty() && changed.isEmpty() && removed.isEmpty()

    /** "2 matches, 5 positions added" and the like, one line per sort of change. */
    fun lines(): List<String> {
        if (cancelled) return listOf("Cancelled: nothing was changed here.")
        if (isEmpty) return listOf("Nothing to bring here: already up to date.")
        val names = listOf(
            Kind.MATCH to ("match" to "matches"), Kind.POSITION to ("position" to "positions"),
            Kind.CATEGORY to ("folder" to "folders"), Kind.BLUNDER to ("error" to "errors"),
            Kind.SET to ("set" to "sets"), Kind.ANSWER to ("quiz answer" to "quiz answers"),
        )
        fun line(counts: Map<String, Int>, verb: String): String? {
            val parts = names.mapNotNull { (kind, n) -> counts[kind]?.takeIf { it > 0 }?.let { "$it ${if (it == 1) n.first else n.second}" } }
            return if (parts.isEmpty()) null else "$verb: ${parts.joinToString()}."
        }
        return listOfNotNull(line(added, "Added"), line(changed, "Updated"), line(removed, "Removed"))
            .ifEmpty { listOf("Updated.") }
    }
}
