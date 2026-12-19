package com.boldblot.backgammonplyground.core

import com.boldblot.backgammonplyground.data.AppJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A cube decision made with fast T-Roller's approximations says so in its engine description; older analyses read as before. */
class FastLabelTest {
    private val probs = listOf(0.6f, 0.2f, 0.01f, 0.1f, 0.005f)
    private fun cube(fast: Boolean, obsolete: Boolean = false) =
        CubeEval(0.5f, 0.6f, 1f, 0.6f, shouldDouble = true, shouldTake = true, optional = false, cubeAvailable = true, probs = probs,
            engine = "PureTD", plies = GameSearch.TC144.code, obsolete = obsolete, fast = fast)

    @Test fun `the label says fast, approximate`() {
        val plain = cube(false).label
        assertFalse(plain, plain.contains("fast"))
        assertEquals(plain + FAST_LABEL, cube(true).label)
        assertTrue(cube(true).label.endsWith(", fast (approximate)"))
        // Obsolete goes last, as before.
        assertEquals(plain + FAST_LABEL + OBSOLETE, cube(true, obsolete = true).label)
    }

    @Test fun `fast is stored only when set, so older analyses read unchanged`() {
        val json = AppJson.encodeToString(cube(false))
        assertFalse(json, json.contains("fast"))
        assertFalse(AppJson.decodeFromString<CubeEval>(json).fast)
        val back = AppJson.decodeFromString<CubeEval>(AppJson.encodeToString(cube(true)))
        assertTrue(back.fast)
        assertEquals(cube(true).label, back.label)
    }

    @Test fun `marking an analysis obsolete keeps its fast flag`() {
        assertTrue(cube(true).markedObsolete().fast)
    }
}
