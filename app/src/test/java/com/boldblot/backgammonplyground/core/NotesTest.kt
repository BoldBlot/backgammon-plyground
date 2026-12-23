package com.boldblot.backgammonplyground.core

import com.boldblot.backgammonplyground.data.AppJson
import com.boldblot.backgammonplyground.data.sync.mergedNotes
import com.boldblot.backgammonplyground.data.sync.noteField
import com.boldblot.backgammonplyground.data.sync.notedDecision
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The user's notes on decisions: kept in the game's record, and synced each by its own time. */
class NotesTest {
    @Test
    fun aRecordWithoutNotesReadsAndIsWrittenAsBefore() {
        val text = AppJson.encodeToString(GameState())
        assertFalse("nothing new in a record without notes", "notes" in text || "\"start\"" in text)
        assertEquals(GameState(), AppJson.decodeFromString<GameState>(text))
    }

    @Test
    fun aNoteIsKeptTrimmedAndABlankOneRemovesIt() {
        val g = GameState().withNote(3, "  hit first ").withNote(5, "too good?")
        assertEquals(mapOf(3 to "hit first", 5 to "too good?"), g.notes)
        assertEquals(g, AppJson.decodeFromString<GameState>(AppJson.encodeToString(g)))
        assertEquals(mapOf(5 to "too good?"), g.withNote(3, " ").notes)
        assertEquals(g.notes, g.withNote(9, "").notes)
    }

    @Test
    fun theFilesOwnAnalysisComesBackWithTheNotes() {
        val now = GameState(marked = setOf(1)).withNote(0, "why?")
        assertEquals(mapOf(0 to "why?"), XgImport.restored(GameState(), now).notes)
    }

    @Test
    fun eachNoteHasATimeOfItsOwn() {
        assertEquals(12, notedDecision(noteField(12)))
        assertNull(notedDecision("note"))
        assertNull(notedDecision("body"))
        assertTrue(noteField(1) != noteField(11))
    }

    @Test
    fun theNewerNoteWinsAndTheOthersStay() {
        val mine = mapOf(1 to "mine", 2 to "mine too", 4 to "only here")
        val theirs = mapOf(1 to "theirs", 2 to "theirs too", 7 to "only there")
        // 1 was changed there later, 2 here; 7 is new there; 4 was removed there later than it was written here.
        assertEquals(mapOf(1 to "theirs", 2 to "mine too", 7 to "only there"), mergedNotes(mine, theirs, newer = setOf(1, 4, 7)))
        assertEquals("nothing newer there", mine, mergedNotes(mine, theirs, emptySet()))
    }
}
