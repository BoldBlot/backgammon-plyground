package com.boldblot.backgammonplyground.ui.deepdive

import com.boldblot.backgammonplyground.data.GridFill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GridFillTest {
    private val limit = 0.02f
    private fun e(vararg losses: Float?) = losses.mapIndexed { i, l -> GridEntry(i, l) }
    private fun area(p: GridPart) = p.w * p.h

    @Test fun closenessFallsFromOneToTheSliver() {
        assertEquals(1f, closeness(0f, limit), 1e-6f)
        assertEquals(0.5f, closeness(0.01f, limit), 1e-6f)
        assertEquals(SLIVER, closeness(0.02f, limit), 1e-6f)
    }

    @Test fun solidIsTheBestPlaysColourOrGrey() {
        val r = gridParts(GridFill.SOLID, e(0.03f, 0f, 0.01f), limit, bestUnselected = false)
        assertFalse(r.greyBackground)
        assertEquals(listOf(GridPart(0f, 0f, 1f, 1f, 1)), r.parts)
        val g = gridParts(GridFill.SOLID, e(0.03f, 0.01f), limit, bestUnselected = true)
        assertTrue(g.greyBackground)
        assertTrue(g.parts.isEmpty())
    }

    @Test fun fixedBarsKeepEveryPlaysColumn() {
        val r = gridParts(GridFill.FIXED_BARS, e(0f, 0.05f, 0.01f, null), limit, bestUnselected = false)
        assertFalse(r.greyBackground)
        // Columns of a quarter; the second (out of the limit) and fourth (illegal) have no bar.
        assertEquals(listOf(0, 2), r.parts.map { it.slot })
        assertEquals(0f, r.parts[0].x, 1e-6f)
        assertEquals(0.5f, r.parts[1].x, 1e-6f)
        assertEquals(0.25f, r.parts[0].w, 1e-6f)
        assertEquals(1f, r.parts[0].h, 1e-6f)
        assertEquals(0.5f, r.parts[1].h, 1e-6f)
        assertEquals(0.5f, r.parts[1].y, 1e-6f)
    }

    @Test fun fixedBarsWithAnUnfollowedBestAreShorterOnGrey() {
        val r = gridParts(GridFill.FIXED_BARS, e(0.004f, 0.012f), limit, bestUnselected = true)
        assertTrue(r.greyBackground)
        assertEquals(2, r.parts.size)
        assertTrue(r.parts.all { it.h < 1f })
        assertEquals(0.8f, r.parts[0].h, 1e-6f)
    }

    @Test fun nothingCloseAndBestUnselectedIsAllGrey() {
        for (f in GridFill.entries) {
            val r = gridParts(f, e(0.05f, 0.09f), limit, bestUnselected = true)
            if (f == GridFill.BLOCKS) assertEquals(listOf(GridPart(0f, 0f, 1f, 1f, GREY_SLOT)), r.parts)
            else { assertTrue(f.name, r.greyBackground); assertTrue(f.name, r.parts.isEmpty()) }
        }
    }

    @Test fun expandableBarsShareTheWidthOfTheClosePlays() {
        val one = gridParts(GridFill.BARS, e(0f, 0.05f, 0.09f), limit, bestUnselected = false)
        assertEquals(1, one.parts.size)
        assertEquals(1f, one.parts[0].w, 1e-6f)
        val three = gridParts(GridFill.BARS, e(0.01f, 0.05f, 0f, 0.015f), limit, bestUnselected = false)
        assertEquals(listOf(0, 2, 3), three.parts.map { it.slot })
        three.parts.forEachIndexed { i, p -> assertEquals(i / 3f, p.x, 1e-6f); assertEquals(1f / 3f, p.w, 1e-6f) }
        assertEquals(1f, three.parts[1].h, 1e-6f)
    }

    @Test fun blocksFillTheSquareWithAreasFollowingCloseness() {
        for (n in 1..4) {
            val losses = listOf(0f, 0.006f, 0.012f, 0.018f).take(n).toTypedArray()
            val r = gridParts(GridFill.BLOCKS, e(*losses), limit, bestUnselected = false)
            assertEquals(n, r.parts.size)
            assertEquals(1f, r.parts.sumOf { area(it).toDouble() }.toFloat(), 1e-4f)
            val total = losses.sumOf { closeness(it, limit).toDouble() }.toFloat()
            r.parts.forEach { assertEquals(closeness(losses[it.slot], limit) / total, area(it), 1e-4f) }
            // The best (slot 0) sits at the top left.
            val best = r.parts.first { it.slot == 0 }
            assertEquals(0f, best.x, 1e-6f); assertEquals(0f, best.y, 1e-6f)
        }
    }

    @Test fun blocksShowAnUnfollowedBestAsAGreyBlock() {
        val r = gridParts(GridFill.BLOCKS, e(0.01f, 0.02f), limit, bestUnselected = true)
        assertFalse(r.greyBackground)
        val grey = r.parts.first { it.slot == GREY_SLOT }
        // Closeness 1 against 0.5 and the sliver: the grey block is the biggest and sits first.
        assertTrue(r.parts.all { area(grey) >= area(it) })
        assertEquals(0f, grey.x, 1e-6f); assertEquals(0f, grey.y, 1e-6f)
        assertEquals(1f, r.parts.sumOf { area(it).toDouble() }.toFloat(), 1e-4f)
        assertEquals(1f / (1f + 0.5f + SLIVER), area(grey), 1e-4f)
    }
}
