package com.boldblot.backgammonplyground.engine

import com.boldblot.backgammonplyground.engine.EngineService.GpuSlot
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which analysis holds the GPU games (Advanced engine settings: GPU games for the background analysis). */
class GpuSlotTest {
    private fun want(setting: Boolean = true, inGame: Boolean = false, two: Boolean = true, main: Boolean = false, back: Boolean = false) =
        EngineService.gpuSlotWanted(setting, inGame, two, main, back)

    @Test
    fun duringAGameTheBackgroundHasIt() {
        assertEquals(GpuSlot.BACKGROUND, want(inGame = true))
        assertEquals(GpuSlot.BACKGROUND, want(inGame = true, main = true))
        assertEquals(GpuSlot.MAIN, want(inGame = true, setting = false))
        assertEquals(GpuSlot.MAIN, want(inGame = true, two = false))
    }

    /** 2026-12-05: between games the GPU went to the idle main analysis, and the background ran T-Roller on the CPU (7 s cube decisions). */
    @Test
    fun outsideAGameTheBackgroundKeepsItWhileMainIsIdle() {
        assertEquals(GpuSlot.BACKGROUND, want(back = true))
        assertEquals(GpuSlot.MAIN, want(back = true, main = true))
        assertEquals(GpuSlot.MAIN, want())
        assertEquals(GpuSlot.MAIN, want(back = true, setting = false))
    }
}
