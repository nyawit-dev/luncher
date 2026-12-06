package com.luncher.domain.layout

import com.luncher.domain.appearance.VerticalAlignment

/**
 * One console row of tiles ([tileWidth] px wide each, [gap] apart, at the 3:2 [TileShape]),
 * scrolled sideways by the view to keep the focused tile in sight: the PlayStation-style home
 * band. The content can be wider than the space the tiles get, unlike [TileGrid], which shares
 * the space out. [nameHeight] more room sits below the row for the focused tile's name, and
 * [verticalAlignment] says where the row sits in [height], if it fits.
 *
 * On Left and Right the focus moves one tile along the row; on Up and Down it leaves the row
 * (null), so the top bar takes it.
 */
class RowLayout(
    private val tileCount: Int,
    tileWidthPx: Int,
    private val gap: Int,
    height: Int = 0,
    verticalAlignment: VerticalAlignment = VerticalAlignment.TOP,
    nameHeight: Int = 0,
    viewportWidth: Int = 0,
) : TileLayout, TileMoves {

    init {
        require(tileCount >= 0) { "tileCount must not be negative: $tileCount" }
        require(tileWidthPx >= 0) { "tileWidth must not be negative: $tileWidthPx" }
        require(gap >= 0) { "gap must not be negative: $gap" }
        require(nameHeight >= 0) { "nameHeight must not be negative: $nameHeight" }
    }

    override val tileWidth: Int = tileWidthPx
    override val tileHeight: Int = tileWidthPx * TileShape.HEIGHT / TileShape.WIDTH

    private val rowHeight: Int = tileHeight + nameHeight

    /** Above the row: room left at the top when it is centered or at the bottom. */
    private val offset: Int = verticalAlignment.offset(if (tileCount == 0) 0 else rowHeight, height)

    // Wide enough that the last tile can also sit in the anchored second slot, with blank
    // room after it: the row scrolls until the end instead of stranding the focus at the edge.
    override val contentWidth: Int = if (tileCount == 0) 0 else maxOf(
        tileCount * tileWidth + (tileCount - 1) * gap,
        viewportWidth + (tileCount - 2).coerceAtLeast(0) * (tileWidth + gap),
    )
    override val contentHeight: Int = offset + if (tileCount == 0) 0 else rowHeight

    override fun left(index: Int): Int = index * (tileWidth + gap)

    override fun top(index: Int): Int = offset

    override fun indexToward(index: Int, direction: Direction): Int? {
        if (tileCount == 0) return null
        return when (direction) {
            Direction.LEFT -> if (index > 0) index - 1 else tileCount - 1
            Direction.RIGHT -> if (index < tileCount - 1) index + 1 else 0
            Direction.UP, Direction.DOWN -> null
        }
    }

    override fun row(index: Int): Int = 0

    override fun slot(index: Int): Int = 2 * index
}
