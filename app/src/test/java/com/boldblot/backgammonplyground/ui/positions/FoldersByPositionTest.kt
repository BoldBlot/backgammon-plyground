package com.boldblot.backgammonplyground.ui.positions

import com.boldblot.backgammonplyground.data.FolderLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoldersByPositionTest {
    @Test fun every_folder_of_a_position_in_the_order_of_the_sidebar() {
        val links = listOf(FolderLink(1, "Checker", 5), FolderLink(2, "Target", 7), FolderLink(1, "Target", 7))
        val by = foldersByPosition(links, order = listOf(7, 5))
        assertEquals(listOf(7L to "Target", 5L to "Checker"), by[1])
        assertEquals(listOf(7L to "Target"), by[2])
        assertNull(by[3])
    }
}
