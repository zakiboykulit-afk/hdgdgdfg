package com.example.data.db

object GridPlacementHelper {

    data class GridSlot(val page: Int, val col: Int, val row: Int)

    fun rectsOverlap(
        colA: Int,
        rowA: Int,
        spanXA: Int,
        spanYA: Int,
        colB: Int,
        rowB: Int,
        spanXB: Int,
        spanYB: Int
    ): Boolean {
        val aRight = colA + spanXA
        val aBottom = rowA + spanYA
        val bRight = colB + spanXB
        val bBottom = rowB + spanYB
        return colA < bRight && aRight > colB && rowA < bBottom && aBottom > rowB
    }

    fun canPlaceAt(
        page: Int,
        col: Int,
        row: Int,
        spanX: Int,
        spanY: Int,
        cols: Int,
        rows: Int,
        items: List<HomeItemEntity>,
        ignoreId: Long = -1L
    ): Boolean {
        if (col < 0 || row < 0 || spanX < 1 || spanY < 1) return false
        if (col + spanX > cols || row + spanY > rows) return false

        for (other in items) {
            if (other.isDock || other.page != page || other.id == ignoreId) continue
            if (rectsOverlap(col, row, spanX, spanY, other.col, other.row, other.spanX, other.spanY)) {
                return false
            }
        }
        return true
    }

    fun findFirstAvailableCell(
        preferredPage: Int,
        pageCount: Int,
        spanX: Int,
        spanY: Int,
        cols: Int,
        rows: Int,
        items: List<HomeItemEntity>
    ): GridSlot? {
        val clampedSpanX = spanX.coerceIn(1, cols)
        val clampedSpanY = spanY.coerceIn(1, rows)
        val pageOrder = buildList {
            if (preferredPage in 0 until pageCount) add(preferredPage)
            for (p in 0 until pageCount) {
                if (p != preferredPage) add(p)
            }
        }
        for (page in pageOrder) {
            for (r in 0..(rows - clampedSpanY)) {
                for (c in 0..(cols - clampedSpanX)) {
                    if (canPlaceAt(page, c, r, clampedSpanX, clampedSpanY, cols, rows, items)) {
                        return GridSlot(page, c, r)
                    }
                }
            }
        }
        return null
    }

    fun findAvailableBottomCell(
        page: Int,
        cols: Int,
        rows: Int,
        items: List<HomeItemEntity>
    ): GridSlot? {
        for (r in (rows - 1) downTo 0) {
            for (c in 0 until cols) {
                if (canPlaceAt(page, c, r, 1, 1, cols, rows, items)) {
                    return GridSlot(page, c, r)
                }
            }
        }
        return null
    }

    fun findFirstAvailableDockSlot(dockSlots: Int, items: List<HomeItemEntity>): Int? {
        val occupied = items.filter { it.isDock }.map { it.dockIndex }.toSet()
        for (i in 0 until dockSlots) {
            if (i !in occupied) return i
        }
        return null
    }

    fun findBlockingItems(
        page: Int,
        col: Int,
        row: Int,
        spanX: Int,
        spanY: Int,
        items: List<HomeItemEntity>,
        ignoreId: Long = -1L
    ): List<HomeItemEntity> {
        return items.filter { other ->
            !other.isDock &&
                other.page == page &&
                other.id != ignoreId &&
                rectsOverlap(col, row, spanX, spanY, other.col, other.row, other.spanX, other.spanY)
        }
    }

    data class BatchRepositionPlan(
        val updatedItems: List<HomeItemEntity>,
        val requiredPageCount: Int
    )

    fun previewBatchTargetSlots(
        count: Int,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        cols: Int,
        rows: Int,
        pageCount: Int,
        allHomeItems: List<HomeItemEntity>,
        movingIds: Set<Long>
    ): List<GridSlot> {
        if (count <= 0 || cols <= 0 || rows <= 0) return emptyList()
        val fixedMultiCell = allHomeItems.filter {
            !it.isDock && it.id !in movingIds && (it.spanX > 1 || it.spanY > 1)
        }

        fun isBlockedByWidget(p: Int, c: Int, r: Int): Boolean {
            return fixedMultiCell.any { w ->
                w.page == p && rectsOverlap(c, r, 1, 1, w.col, w.row, w.spanX, w.spanY)
            }
        }

        val chosen = mutableListOf<GridSlot>()
        val chosenSet = HashSet<GridSlot>()
        val clampedPage = targetPage.coerceIn(0, 5)
        val clampedCol = targetCol.coerceIn(0, cols - 1)
        val clampedRow = targetRow.coerceIn(0, rows - 1)

        // 1. Fill forward from (targetCol, targetRow) on targetPage
        for (r in clampedRow until rows) {
            val startC = if (r == clampedRow) clampedCol else 0
            for (c in startC until cols) {
                if (chosen.size >= count) break
                if (!isBlockedByWidget(clampedPage, c, r)) {
                    val slot = GridSlot(clampedPage, c, r)
                    if (chosenSet.add(slot)) chosen.add(slot)
                }
            }
            if (chosen.size >= count) break
        }

        // 2. If still needing slots, use earlier slots on targetPage (scanning backwards cleanly from anchor)
        if (chosen.size < count) {
            for (r in clampedRow downTo 0) {
                val endC = if (r == clampedRow) clampedCol - 1 else cols - 1
                for (c in endC downTo 0) {
                    if (chosen.size >= count) break
                    if (!isBlockedByWidget(clampedPage, c, r)) {
                        val slot = GridSlot(clampedPage, c, r)
                        if (chosenSet.add(slot)) chosen.add(slot)
                    }
                }
                if (chosen.size >= count) break
            }
        }

        // 3. Overflow onto subsequent pages (or existing pages) up to max 6 pages
        val maxPages = maxOf(pageCount, clampedPage + 1).coerceIn(1, 6)
        for (p in (clampedPage + 1) until 6) {
            if (chosen.size >= count) break
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (chosen.size >= count) break
                    if (!isBlockedByWidget(p, c, r)) {
                        val slot = GridSlot(p, c, r)
                        if (chosenSet.add(slot)) chosen.add(slot)
                    }
                }
                if (chosen.size >= count) break
            }
        }
        if (chosen.size < count) {
            for (p in 0 until minOf(clampedPage, maxPages)) {
                if (chosen.size >= count) break
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        if (chosen.size >= count) break
                        if (!isBlockedByWidget(p, c, r)) {
                            val slot = GridSlot(p, c, r)
                            if (chosenSet.add(slot)) chosen.add(slot)
                        }
                    }
                    if (chosen.size >= count) break
                }
            }
        }

        return chosen
    }

    fun computeBatchHomeReposition(
        movingItems: List<HomeItemEntity>,
        allHomeItems: List<HomeItemEntity>,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        cols: Int,
        rows: Int,
        pageCount: Int
    ): BatchRepositionPlan {
        val movable = movingItems.filter { it.spanX == 1 && it.spanY == 1 }
        if (movable.isEmpty()) return BatchRepositionPlan(emptyList(), pageCount)

        val movingIds = movable.map { it.id }.toSet()
        val destSlots = previewBatchTargetSlots(
            count = movable.size,
            targetPage = targetPage,
            targetCol = targetCol,
            targetRow = targetRow,
            cols = cols,
            rows = rows,
            pageCount = pageCount,
            allHomeItems = allHomeItems,
            movingIds = movingIds
        )
        if (destSlots.size < movable.size) {
            return BatchRepositionPlan(emptyList(), pageCount)
        }

        val destSet = destSlots.toSet()
        val maxUsedPage = maxOf(pageCount - 1, destSlots.maxOfOrNull { it.page } ?: 0)
        var newPageCount = (maxUsedPage + 1).coerceIn(pageCount, 6)

        val updated = mutableListOf<HomeItemEntity>()
        movable.forEachIndexed { idx, item ->
            val dst = destSlots[idx]
            updated.add(
                item.copy(
                    isDock = false,
                    dockIndex = -1,
                    page = dst.page,
                    col = dst.col,
                    row = dst.row
                )
            )
        }

        // Displace any non-moving 1x1 home items sitting in destSlots into vacated cells or free grid slots
        val displaced = allHomeItems.filter { item ->
            !item.isDock &&
                item.id !in movingIds &&
                item.spanX == 1 &&
                item.spanY == 1 &&
                GridSlot(item.page, item.col, item.row) in destSet
        }

        if (displaced.isNotEmpty()) {
            val fixedMultiCell = allHomeItems.filter {
                !it.isDock && it.id !in movingIds && (it.spanX > 1 || it.spanY > 1)
            }
            val stationarySingleIds = allHomeItems
                .filter { !it.isDock && it.id !in movingIds && it.spanX == 1 && it.spanY == 1 }
                .filter { GridSlot(it.page, it.col, it.row) !in destSet }
                .map { GridSlot(it.page, it.col, it.row) }
                .toHashSet()

            fun isOccupied(slot: GridSlot): Boolean {
                if (slot in destSet || slot in stationarySingleIds) return true
                return fixedMultiCell.any { w ->
                    w.page == slot.page && rectsOverlap(slot.col, slot.row, 1, 1, w.col, w.row, w.spanX, w.spanY)
                }
            }

            // Prefer cells vacated by moving items first so displaced items cleanly trade places
            val freePool = mutableListOf<GridSlot>()
            val freeSeen = HashSet<GridSlot>()
            movable.filter { !it.isDock }.forEach { old ->
                val s = GridSlot(old.page, old.col, old.row)
                if (!isOccupied(s) && freeSeen.add(s)) {
                    freePool.add(s)
                }
            }

            val pageOrder = buildList {
                if (targetPage in 0 until 6) add(targetPage)
                for (p in 0 until 6) {
                    if (p != targetPage) add(p)
                }
            }
            for (p in pageOrder) {
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val s = GridSlot(p, c, r)
                        if (!isOccupied(s) && freeSeen.add(s)) {
                            freePool.add(s)
                        }
                    }
                }
            }

            displaced.forEachIndexed { idx, item ->
                val fallbackSlot = freePool.getOrNull(idx)
                if (fallbackSlot != null) {
                    newPageCount = maxOf(newPageCount, (fallbackSlot.page + 1).coerceIn(1, 6))
                    updated.add(
                        item.copy(
                            page = fallbackSlot.page,
                            col = fallbackSlot.col,
                            row = fallbackSlot.row
                        )
                    )
                }
            }
        }

        return BatchRepositionPlan(updatedItems = updated, requiredPageCount = newPageCount)
    }
}
