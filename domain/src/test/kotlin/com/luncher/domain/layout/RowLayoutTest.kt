package com.luncher.domain.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RowLayoutTest {

    private val row = RowLayout(tileCount = 5, tileWidthPx = 120, gap = 18)

    @Test
    fun `one row of fixed 3 by 2 tiles`() {
        assertEquals(120, row.tileWidth)
        assertEquals(80, row.tileHeight)   // 120 * 2 / 3
        assertEquals(5 * 120 + 4 * 18, row.contentWidth)
        assertEquals(80, row.contentHeight)
        assertEquals(listOf(0, 138, 276, 414, 552), (0..4).map(row::left))
        assertEquals(List(5) { 0 }, (0..4).map(row::top))
    }

    @Test
    fun `leaves room to anchor the last tile in the second slot`() {
        val row = RowLayout(tileCount = 5, tileWidthPx = 120, gap = 18, viewportWidth = 400)

        // The last tile's anchored scroll (its left minus one slot) fits the content width.
        assertEquals(400 + 3 * 138, row.contentWidth)
    }

    @Test
    fun `moves along the row only`() {
        assertEquals(1, row.indexToward(0, Direction.RIGHT))
        assertEquals(0, row.indexToward(1, Direction.LEFT))
        assertEquals(4, row.indexToward(0, Direction.LEFT))
        assertEquals(0, row.indexToward(4, Direction.RIGHT))
        assertNull(row.indexToward(2, Direction.UP))
        assertNull(row.indexToward(2, Direction.DOWN))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `needs a non-negative tile count`() {
        RowLayout(tileCount = -1, tileWidthPx = 120, gap = 18)
    }
}
