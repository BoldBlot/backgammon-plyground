package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.core.MatchRules
import com.boldblot.backgammonplyground.core.MatchState
import com.boldblot.backgammonplyground.core.Opponent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Data stored before 0.10.0 that names GNU BG or Open Sage still loads; PureTD plays and analyzes instead. */
class RetiredEnginesTest {

    @Test
    fun onlyPureTdIsOffered() {
        assertEquals(listOf(EngineKind.PURETD), EngineKind.available)
        assertEquals(EngineKind.PURETD, EngineKind.GNUBG.current)
        assertEquals(EngineKind.PURETD, EngineKind.SAGE.current)
        assertTrue(EngineKind.GNUBG.retired && EngineKind.SAGE.retired && !EngineKind.PURETD.retired)
    }

    @Test
    fun aMatchInProgressAgainstARetiredEngineStillDecodes() {
        for (k in listOf(EngineKind.GNUBG, EngineKind.SAGE)) {
            val json = AppJson.encodeToString(MatchState.serializer(), MatchState(rules = MatchRules(length = 5), cpuLevel = CpuLevel.STRONG, engine = k))
            assertTrue(json, json.contains("\"${k.name}\""))
            val m = AppJson.decodeFromString(MatchState.serializer(), json)
            assertEquals(k, m.engine)
            // Repository.loadCurrent then carries it on against PureTD.
            assertEquals(EngineKind.PURETD, m.copy(engine = m.engine.current).engine)
        }
    }

    @Test
    fun pastMatchesKeepTheirOpponentsName() {
        assertEquals("GNU BG PR <1", Opponent.name("GNUBG@MAXIMUM"))
        assertEquals("Open Sage PR <2", Opponent.name("SAGE@STRONG"))
        assertEquals("PureTD PR <1", Opponent.name("MAXIMUM"))
    }
}
