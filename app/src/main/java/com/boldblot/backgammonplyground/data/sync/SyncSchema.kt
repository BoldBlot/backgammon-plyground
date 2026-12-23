package com.boldblot.backgammonplyground.data.sync

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * What sync between devices needs to know about the rows, kept beside them (schema 14): each row's global ID, when
 * each part of it last changed, and what was deleted. SQL triggers keep these up to date, so the code that writes
 * the data does not have to.
 */

/** The global ID of a row; kept after the row is deleted, so that an undo gives it back the same one. */
@Entity(tableName = "sync_rows", primaryKeys = ["kind", "localId"], indices = [Index("kind", "uid")])
data class SyncRowEntity(val kind: String, val localId: Long, val uid: String)

/** When [field] of the row last changed (ms); the fields [Field.DELETED] and [Field.DROPPED] mark rows that are gone. */
@Entity(tableName = "sync_times", primaryKeys = ["kind", "uid", "field"])
data class SyncTimeEntity(val kind: String, val uid: String, val field: String, val at: Long)

/** [quiet]: a sync is applying another device's changes, so the triggers record nothing. */
@Entity(tableName = "sync_control")
data class SyncControlEntity(@PrimaryKey val id: Int = 0, val quiet: Boolean = false)

object Kind {
    const val MATCH = "match"
    const val GAME = "game"
    const val BLUNDER = "blunder"
    const val CATEGORY = "category"
    const val POSITION = "position"
    const val LINK = "link"
    const val SET = "set"
    const val SET_POSITION = "setpos"
    const val ANSWER = "answer"

    /** Their deletion is final; the others can come back (undo, saved again) if changed after it. */
    val FINAL = setOf(MATCH, GAME, SET, SET_POSITION, ANSWER)
}

object Field {
    const val DELETED = "deleted"
    /** Removed by this device's own limit: not a deletion for other devices, and not to be brought back here. */
    const val DROPPED = "dropped"
    const val RESTORED = "restored"
    const val LINKED = "linked"
    const val BODY = "body"
    const val STATS = "stats"
    const val FAVOURITE = "fav"
    const val NOTE = "note"
    const val ANSWER = "answer"
    const val PLAYED = "played"
    const val LABELS = "labels"
    const val LEARNED = "learned"
    const val QUIZ = "quiz"
    const val ANALYSIS = "analysis"
}

/** The triggers and the backfill, run each time the database is opened. */
object SyncSql {

    private const val NOW = "CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER)"
    private const val NEW_UID = "lower(hex(randomblob(16)))"
    private const val LOUD = "(SELECT quiet FROM sync_control WHERE id = 0) IS NOT 1"

    private class Table(
        val name: String,
        val kind: String,
        /** Field to the columns whose change stamps it. */
        val fields: Map<String, List<String>> = emptyMap(),
        /** An extra condition on the stamping of a change. */
        val onlyIf: String? = null,
    )

    private val tables = listOf(
        Table(
            "matches", Kind.MATCH, mapOf(
                Field.STATS to listOf("inStats"),
                Field.FAVOURITE to listOf("favourite"),
                // Corrected by hand, for a match from a file.
                Field.PLAYED to listOf("playedAt"),
                Field.BODY to listOf("finishedAt", "status", "humanScore", "cpuScore", "winner", "games", "humanPerformance", "cpuPerformance", "blundersBoth"),
            ),
        ),
        // Cleared records (to save space) are this device's own business.
        Table("games", Kind.GAME, mapOf(Field.BODY to listOf("winner", "winType", "points", "summary", "record", "originalRecord", "originalSummary")), onlyIf = "NEW.record <> ''"),
        Table("blunders", Kind.BLUNDER, mapOf(Field.BODY to listOf("error", "record", "marked", "opponent"))),
        Table("categories", Kind.CATEGORY, mapOf(Field.BODY to listOf("name", "sort", "filter", "autoAdd"))),
        Table(
            "positions", Kind.POSITION, mapOf(
                Field.NOTE to listOf("note"),
                Field.ANSWER to listOf("myAnswer"),
                Field.PLAYED to listOf("played"),
                Field.LABELS to listOf("labels"),
                Field.LEARNED to listOf("learnedAt"),
                Field.QUIZ to listOf("lastRight", "lastNeutral", "lastTrend", "lastAnswer", "quizRight", "quizWrong", "quizNeutral"),
                Field.ANALYSIS to listOf("analysis"),
            ),
        ),
        Table("position_sets", Kind.SET, mapOf(Field.BODY to listOf("name", "bottomName", "topName", "matchLength"))),
        Table("set_positions", Kind.SET_POSITION, mapOf(Field.BODY to listOf("analysis", "lastRight", "lastNeutral", "lastAnswer", "played"))),
        // The player's grade of an answer (0.11.0) can change after the row was sent.
        Table("quiz_answers", Kind.ANSWER, mapOf(Field.BODY to listOf("rating"))),
    )

    private fun uidOf(kind: String, id: String) = "(SELECT uid FROM sync_rows WHERE kind = '$kind' AND localId = $id)"

    // Delete and insert, not INSERT OR REPLACE: inside a trigger the outer statement's conflict rule wins.
    private fun stamp(kind: String, uid: String, field: String, condition: String = "1") =
        "DELETE FROM sync_times WHERE kind = '$kind' AND uid = $uid AND field = '$field' AND $condition; " +
            "INSERT INTO sync_times (kind, uid, field, at) SELECT '$kind', $uid, '$field', $NOW WHERE $uid IS NOT NULL AND $condition; "

    private fun forget(kind: String, uid: String) =
        "DELETE FROM sync_times WHERE kind = '$kind' AND uid = $uid AND field IN ('${Field.DELETED}', '${Field.DROPPED}') AND $LOUD; "

    private fun trigger(name: String, header: String, body: String) = listOf(
        "DROP TRIGGER IF EXISTS $name",
        "CREATE TRIGGER $name $header BEGIN $body END",
    )

    private fun triggers(t: Table): List<String> {
        val new = uidOf(t.kind, "NEW.id")
        val old = uidOf(t.kind, "OLD.id")
        // A row put back by an undo is newer than its deletion.
        val restored = "$LOUD AND EXISTS (SELECT 1 FROM sync_times WHERE kind = '${t.kind}' AND uid = $new AND field = '${Field.DELETED}')"
        val insert = trigger(
            "sync_${t.name}_insert", "AFTER INSERT ON ${t.name}",
            "INSERT INTO sync_rows (kind, localId, uid) SELECT '${t.kind}', NEW.id, $NEW_UID " +
                "WHERE NOT EXISTS (SELECT 1 FROM sync_rows WHERE kind = '${t.kind}' AND localId = NEW.id); " +
                stamp(t.kind, new, Field.RESTORED, restored) + forget(t.kind, new),
        )
        val delete = trigger(
            "sync_${t.name}_delete", "AFTER DELETE ON ${t.name} WHEN $LOUD",
            stamp(t.kind, old, Field.DELETED),
        )
        val updates = t.fields.flatMap { (field, columns) ->
            val changed = columns.joinToString(" OR ") { "OLD.$it IS NOT NEW.$it" }
            val extra = t.onlyIf?.let { " AND $it" } ?: ""
            trigger(
                "sync_${t.name}_$field", "AFTER UPDATE OF ${columns.joinToString()} ON ${t.name} WHEN $LOUD AND ($changed)$extra",
                stamp(t.kind, new, field),
            )
        }
        return insert + delete + updates
    }

    private fun linkUid(row: String) =
        "(SELECT p.uid || '/' || c.uid FROM sync_rows p, sync_rows c WHERE p.kind = '${Kind.POSITION}' AND p.localId = $row.positionId " +
            "AND c.kind = '${Kind.CATEGORY}' AND c.localId = $row.categoryId)"

    private fun linkTriggers() =
        trigger(
            "sync_link_insert", "AFTER INSERT ON position_categories WHEN $LOUD",
            forget(Kind.LINK, linkUid("NEW")) + stamp(Kind.LINK, linkUid("NEW"), Field.LINKED),
        ) + trigger(
            "sync_link_delete", "AFTER DELETE ON position_categories WHEN $LOUD",
            stamp(Kind.LINK, linkUid("OLD"), Field.DELETED),
        )

    private fun backfill(kind: String, table: String, column: String, condition: String = "1") =
        "INSERT INTO sync_rows (kind, localId, uid) SELECT '$kind', x.id, $NEW_UID FROM (SELECT DISTINCT $column AS id FROM $table WHERE $condition) x " +
            "WHERE NOT EXISTS (SELECT 1 FROM sync_rows r WHERE r.kind = '$kind' AND r.localId = x.id)"

    val onOpen: List<String> = buildList {
        add("INSERT INTO sync_control (id, quiet) SELECT 0, 0 WHERE NOT EXISTS (SELECT 1 FROM sync_control)")
        add("UPDATE sync_control SET quiet = 0")
        tables.forEach { addAll(triggers(it)) }
        addAll(linkTriggers())
        tables.forEach { add(backfill(it.kind, it.name, "id")) }
        // Errors and quiz answers outlive their match or position, and still need to name it.
        add(backfill(Kind.MATCH, "blunders", "matchId"))
        add(backfill(Kind.POSITION, "quiz_answers", "positionId", "positionId > 0"))
    }
}
