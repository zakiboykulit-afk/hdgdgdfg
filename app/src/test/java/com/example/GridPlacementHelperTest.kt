package com.example

import com.example.data.db.GridPlacementHelper
import com.example.data.db.HomeItemEntity
import com.example.data.db.HomeItemType
import com.example.data.system.WidgetSpanCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GridPlacementHelperTest {

    @Test
    fun canPlaceAt_detectsOutOfBoundsAndOverlap() {
        val existing = listOf(
            HomeItemEntity(
                id = 1L,
                itemType = HomeItemType.WIDGET,
                page = 0,
                col = 1,
                row = 1,
                spanX = 2,
                spanY = 2
            )
        )

        assertFalse(GridPlacementHelper.canPlaceAt(0, 1, 1, 1, 1, 5, 6, existing))
        assertFalse(GridPlacementHelper.canPlaceAt(0, 2, 2, 1, 1, 5, 6, existing))
        assertFalse(GridPlacementHelper.canPlaceAt(0, 4, 0, 2, 1, 5, 6, existing))
        assertTrue(GridPlacementHelper.canPlaceAt(0, 0, 0, 1, 1, 5, 6, existing))
        assertTrue(GridPlacementHelper.canPlaceAt(0, 3, 1, 2, 2, 5, 6, existing))
        // Ignoring own id allows resize/move validation
        assertTrue(GridPlacementHelper.canPlaceAt(0, 1, 1, 3, 2, 5, 6, existing, ignoreId = 1L))
    }

    @Test
    fun findFirstAvailableCell_skipsOccupiedAndFindsNextFreeSlot() {
        val items = listOf(
            HomeItemEntity(id = 1L, itemType = HomeItemType.APP, page = 0, col = 0, row = 0),
            HomeItemEntity(id = 2L, itemType = HomeItemType.APP, page = 0, col = 1, row = 0)
        )
        val slot = GridPlacementHelper.findFirstAvailableCell(
            preferredPage = 0,
            pageCount = 1,
            spanX = 1,
            spanY = 1,
            cols = 4,
            rows = 4,
            items = items
        )
        assertNotNull(slot)
        assertEquals(0, slot!!.page)
        assertEquals(2, slot.col)
        assertEquals(0, slot.row)
    }

    @Test
    fun findFirstAvailableDockSlot_respectsCapacity() {
        val dock = listOf(
            HomeItemEntity(id = 1L, itemType = HomeItemType.APP, page = -1, col = 0, row = 0, isDock = true, dockIndex = 0),
            HomeItemEntity(id = 2L, itemType = HomeItemType.APP, page = -1, col = 2, row = 0, isDock = true, dockIndex = 2)
        )
        assertEquals(1, GridPlacementHelper.findFirstAvailableDockSlot(4, dock))

        val fullDock = (0 until 4).map { idx ->
            HomeItemEntity(id = idx.toLong(), itemType = HomeItemType.APP, page = -1, col = idx, row = 0, isDock = true, dockIndex = idx)
        }
        assertNull(GridPlacementHelper.findFirstAvailableDockSlot(4, fullDock))
    }

    @Test
    fun widgetSpanCalculator_computesStandardAndroidCells() {
        assertEquals(1, WidgetSpanCalculator.cellsForDp(40))
        assertEquals(2, WidgetSpanCalculator.cellsForDp(110))
        assertEquals(4, WidgetSpanCalculator.cellsForDp(250))
    }
}
