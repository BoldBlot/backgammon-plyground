package com.boldblot.backgammonplyground.ui.components

import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.GameSearch
import com.boldblot.backgammonplyground.core.MoveFilter
import org.junit.Assert.assertEquals
import org.junit.Test

class DepthIconTest {

    @Test
    fun plainPlyCountsAndClamp() {
        assertEquals(DepthIconSpec.PlyBars(1, incomplete = false), depthIconSpec(Depth(0)))
        assertEquals(DepthIconSpec.PlyBars(1, incomplete = false), depthIconSpec(Depth(1)))
        assertEquals(DepthIconSpec.PlyBars(2, incomplete = false), depthIconSpec(Depth(2, MoveFilter.FAST)))
        assertEquals(DepthIconSpec.PlyBars(3, incomplete = true), depthIconSpec(Depth(3, MoveFilter.WIDE, incomplete = true)))
        assertEquals(DepthIconSpec.PlyBars(4, incomplete = false), depthIconSpec(Depth(6, MoveFilter.ALL)))
        // FAST4 has games == 0 so it renders as 4-ply bars rather than a T-Roller badge.
        assertEquals(DepthIconSpec.PlyBars(4, incomplete = false), depthIconSpec(Depth.of(GameSearch.FAST4.code)))
        assertEquals(DepthIconSpec.PlyBars(4, incomplete = false), depthIconSpec(Depth(4, MoveFilter.FAST, GameSearch.FAST4)))
    }

    @Test
    fun tRollerAndLegacyGameSearchDotCounts() {
        assertEquals(DepthIconSpec.TRoller(1, incomplete = false), depthIconSpec(Depth.of(GameSearch.T48.code)))
        assertEquals(DepthIconSpec.TRoller(1, incomplete = false), depthIconSpec(Depth.of(GameSearch.T48G2.code)))
        assertEquals(DepthIconSpec.TRoller(1, incomplete = false), depthIconSpec(Depth.of(GameSearch.T48G3.code)))
        assertEquals(DepthIconSpec.TRoller(1, incomplete = false), depthIconSpec(Depth.of(GameSearch.TC48.code)))
        assertEquals(DepthIconSpec.TRoller(2, incomplete = false), depthIconSpec(Depth.of(GameSearch.T144.code)))
        assertEquals(DepthIconSpec.TRoller(2, incomplete = true), depthIconSpec(Depth.of(GameSearch.T144G3.code + Depth.INCOMPLETE)))
        assertEquals(DepthIconSpec.TRoller(2, incomplete = false), depthIconSpec(Depth.of(GameSearch.TC144.code)))
        assertEquals(DepthIconSpec.TRoller(3, incomplete = false), depthIconSpec(Depth.of(GameSearch.T288.code)))
        assertEquals(DepthIconSpec.TRoller(3, incomplete = false), depthIconSpec(Depth.of(GameSearch.T288G2.code)))
        assertEquals(DepthIconSpec.TRoller(3, incomplete = false), depthIconSpec(Depth.of(GameSearch.TC288.code)))

        // Legacy 0.9.20 game searches map cleanly by game count.
        assertEquals(DepthIconSpec.TRoller(1, incomplete = false), depthIconSpec(Depth.of(GameSearch.G36.code)))
        assertEquals(DepthIconSpec.TRoller(2, incomplete = false), depthIconSpec(Depth.of(GameSearch.G108.code)))
        assertEquals(DepthIconSpec.TRoller(2, incomplete = false), depthIconSpec(Depth.of(GameSearch.G144.code)))
        assertEquals(DepthIconSpec.TRoller(3, incomplete = false), depthIconSpec(Depth.of(GameSearch.G288.code)))
        assertEquals(DepthIconSpec.TRoller(1, incomplete = false), depthIconSpec(Depth.of(GameSearch.C44.code)))
        assertEquals(DepthIconSpec.TRoller(1, incomplete = false), depthIconSpec(Depth.of(GameSearch.C48.code)))
        assertEquals(DepthIconSpec.TRoller(3, incomplete = false), depthIconSpec(Depth.of(GameSearch.C288.code)))
    }
}
