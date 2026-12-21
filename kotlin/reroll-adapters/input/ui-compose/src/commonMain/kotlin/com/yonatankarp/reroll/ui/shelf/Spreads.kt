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

    /** The rows of cards on the open page, as the page was last laid out; their number keys pick only these. */
    var openRows: IntRange = IntRange.EMPTY

    /** The row of cards holding the keyboard's focus, if one does. */
    var focusedRow: Int? = null

    /** How many times Page Down or Page Up turned the page from under the card that held the keyboard's focus. */
    var cardsGone by mutableIntStateOf(0)
        private set

    /**
     * Turns [by] pages, forward or back, staying within the first and the last. A turn [byKey] takes away the card
     * that held the keyboard's focus, if one did, and is counted in [cardsGone]; a button turning keeps its own focus.
     */
    fun turn(by: Int, byKey: Boolean = false) {
        val to = (open + by).coerceIn(0, count - 1)
        if (to != open && byKey && focusedRow != null) cardsGone++
        open = to
    }
}
