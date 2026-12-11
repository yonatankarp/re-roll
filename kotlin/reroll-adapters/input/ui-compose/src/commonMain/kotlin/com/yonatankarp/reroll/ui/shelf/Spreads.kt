package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * The rows of cards, [heights] tall, laid out page by page down a page [room] tall, [gap] between two rows: each page
 * takes rows in turn while the next still fits whole, so no card is cut at the page's foot; a row taller than the page
 * has a page to itself. Each page is the rows it holds, by their places in [heights].
 */
internal fun spreads(heights: List<Int>, room: Int, gap: Int): List<IntRange> {
    val pages = mutableListOf<IntRange>()
    var first = 0
    var used = 0
    heights.forEachIndexed { row, height ->
        val needed = if (row == first) height else used + gap + height
        if (row > first && needed > room) {
            pages += first until row
            first = row
            used = height
        } else {
            used = needed
        }
    }
    if (heights.isNotEmpty()) pages += first until heights.size
    return pages
}

/** Which page of the shelf's cards is open, of how many there are; turned by the page's buttons and keys. */
internal class Paging {
    /** The open page, from the first. */
    var open by mutableIntStateOf(0)
        private set

    /** How many pages there are, as the page was last laid out. */
    var count by mutableIntStateOf(1)
        private set

    /** Sets how many pages there are, the open one staying within them. */
    fun counted(pages: Int) {
        count = pages.coerceAtLeast(1)
        open = open.coerceAtMost(count - 1)
    }

    /** How many times a page was turned to another. */
    var turns by mutableIntStateOf(0)
        private set

    /** Turns [by] pages, forward or back, staying within the first and the last. */
    fun turn(by: Int) {
        val to = (open + by).coerceIn(0, count - 1)
        if (to != open) turns++
        open = to
    }
}
