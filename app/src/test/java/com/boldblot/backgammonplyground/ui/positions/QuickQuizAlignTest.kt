package com.boldblot.backgammonplyground.ui.positions

import android.net.Uri
import com.boldblot.backgammonplyground.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Align Quick Quiz (0.11.7): which spec the button starts, and how the button looks. */
class QuickQuizAlignTest {
    /** A saved quick quiz that is not the aligned one: encoding it needs the real [Uri], so only its text is used here. */
    private val saved = "saved-quick-quiz"

    @Test
    fun alignedSpecIsTheDueQuiz() {
        val a = QuizSpec.ALIGNED
        assertEquals(emptyList<Long>(), a.folders)
        assertEquals(emptySet<String>(), a.filter)
        assertEquals(20, a.limit)
        assertEquals(QuizOrder.DUE, a.order)
        assertTrue(a.relearn)
        assertEquals(0, a.seconds)
        assertTrue(a.record)
        assertFalse(a.friend)
    }

    @Test
    fun quickIsAlignedOnlyWithSpacedRepetitionAndAlign() {
        assertEquals(QuizSpec.ALIGNED, QuizSpec.quick(Settings(srsEnabled = true, srsAlignQuick = true)))
        assertEquals(QuizSpec.ALIGNED, QuizSpec.quick(Settings(srsEnabled = true, srsAlignQuick = true, quickQuiz = saved)))
        // Not aligned: the saved quick quiz (or the default when none is saved).
        assertEquals(QuizSpec.QUICK_DEFAULT, QuizSpec.quick(Settings(srsEnabled = true, srsAlignQuick = false)))
        assertEquals(QuizSpec.QUICK_DEFAULT, QuizSpec.quick(Settings(srsEnabled = false, srsAlignQuick = true)))
        assertEquals(QuizSpec.QUICK_DEFAULT, QuizSpec.quick(Settings(srsEnabled = false, srsAlignQuick = false)))
        assertNotEquals(QuizSpec.ALIGNED, QuizSpec.QUICK_DEFAULT)
    }

    @Test
    fun alignedFollowsBothSettings() {
        assertTrue(QuizSpec.aligned(Settings(srsEnabled = true, srsAlignQuick = true)))
        assertFalse(QuizSpec.aligned(Settings(srsEnabled = true, srsAlignQuick = false)))
        assertFalse(QuizSpec.aligned(Settings(srsEnabled = false, srsAlignQuick = true)))
    }

    @Test
    fun alignedRoundTripsThroughEncodeAndDecode() {
        // The codec uses android.net.Uri, which the plain unit tests only stub: skipped there, run where it is real.
        assumeTrue(Uri.encode("a b") == "a%20b")
        assertEquals(QuizSpec.ALIGNED, QuizSpec.decode(QuizSpec.ALIGNED.encode()))
    }

    @Test
    fun lookIsPlainUnlessAlignedWithColours() {
        for (toAsk in listOf(0, 1, 25)) {
            assertEquals(QuickQuizLook.PLAIN, quickQuizLook(aligned = false, colours = true, toAsk = toAsk))
            assertEquals(QuickQuizLook.PLAIN, quickQuizLook(aligned = true, colours = false, toAsk = toAsk))
            assertEquals(QuickQuizLook.PLAIN, quickQuizLook(aligned = false, colours = false, toAsk = toAsk))
        }
    }

    @Test
    fun lookIsDueWhenSomethingIsToAskAndClearWhenNot() {
        assertEquals(QuickQuizLook.DUE, quickQuizLook(aligned = true, colours = true, toAsk = 1))
        assertEquals(QuickQuizLook.DUE, quickQuizLook(aligned = true, colours = true, toAsk = 40))
        assertEquals(QuickQuizLook.CLEAR, quickQuizLook(aligned = true, colours = true, toAsk = 0))
    }
}
