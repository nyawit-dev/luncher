package com.luncher.domain.appearance

/** How the home screen arranges its tiles: a wrapping grid, or one console row to slide along. */
enum class HomeLayout {
    /** Rows of tiles, wrapping to the next row. */
    GRID,

    /** One row of fixed-size tiles, scrolled sideways to keep the focused tile in sight. */
    CAROUSEL,
}
