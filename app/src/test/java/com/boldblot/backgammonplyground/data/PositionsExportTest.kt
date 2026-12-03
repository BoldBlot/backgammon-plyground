package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.core.StudyPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** My positions → Export: plain XGIDs, one per line, that read back as the same positions; no analysis. */
class PositionsExportTest {

    private val lines = listOf(
        "XGID=-BBBBCB------------bbbbcb-:0:0:1:52:0:0:0:0:10",      // checker play
        "XGID=-b----E-C---eE---c-e----B-:0:0:1:00:0:0:0:0:10",      // double / no double
        "XGID=-CBaCBD-----a----a-bbbbca-:1:0:-1:D:0:0:3:0:10",      // take / pass
    )

    @Test
    fun exportIsXgidLinesThatReadBack() {
        val stored = lines.map { StudyPosition.parse(it) }
        val text = PositionsRepository.exportText(stored.map { Triple(it.xgid, it.doubled, it.beavers) })
        val out = text.trim().lines()
        assertEquals(stored.size, out.size)
        out.forEach { assert(it.startsWith("XGID=")) { it } }
        // Nothing but the IDs: no JSON, no analysis.
        assertFalse(text.contains('{') || text.contains("analysis", ignoreCase = true) || text.contains("equity", ignoreCase = true))
        // Each line is the same position, with the double on offer kept.
        out.zip(stored).forEach { (line, p) ->
            val back = StudyPosition.parse(line)
            assertEquals(p.xgid, back.xgid)
            assertEquals(p.doubled, back.doubled)
        }
    }

    @Test
    fun unreadablePositionsAreLeftOut() {
        assert(PositionsRepository.exportText(listOf(Triple("not an xgid", false, false))).isBlank())
    }
}
