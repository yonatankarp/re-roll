package com.yonatankarp.reroll.ui.shelf

import kotlin.test.Test
import kotlin.test.assertEquals

// The shelf's rows of cards laid out page by page down a page 500 tall, 16 between two rows, each page taking whole
// rows only.
class SpreadsTest {
    @Test
    fun `rows go onto a page while the next still fits whole`() {
        // Given
        val cases = listOf(
            Case("no rows, no pages", heights = emptyList(), expected = emptyList()),
            Case("one row on one page", heights = listOf(400), expected = listOf(0..0)),
            Case("two rows that fit exactly share a page", heights = listOf(242, 242), expected = listOf(0..1)),
            Case("two rows a pixel too tall for one page", heights = listOf(242, 243), expected = listOf(0..0, 1..1)),
            Case("rows of one page each", heights = listOf(400, 400, 400), expected = listOf(0..0, 1..1, 2..2)),
            Case("a full page, then the rest", heights = listOf(150, 150, 150, 150), expected = listOf(0..2, 3..3)),
            Case("a row taller than the page first, alone", heights = listOf(600, 100, 100), expected = listOf(0..0, 1..2)),
            Case("a row taller than the page in the middle, alone", heights = listOf(100, 600, 100), expected = listOf(0..0, 1..1, 2..2)),
            Case("a row taller than the page last, alone", heights = listOf(100, 100, 600), expected = listOf(0..1, 2..2)),
        )
        val expected = cases.map { it.name to it.expected }

        // When
        val actual = cases.map { it.name to spreads(it.heights, ROOM, GAP) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning past the last page stays on it`() {
        // Given
        val paging = Paging().apply { counted(2) }
        val expected = 1

        // When
        paging.turn(1)
        paging.turn(1)
        val actual = paging.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning back from the first page stays on it`() {
        // Given
        val paging = Paging().apply { counted(3) }
        val expected = 0

        // When
        paging.turn(-1)
        val actual = paging.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fewer pages than the one open leave the last open`() {
        // Given
        val paging = Paging().apply {
            counted(4)
            turn(3)
        }
        val expected = 1

        // When
        paging.counted(2)
        val actual = paging.open

        // Then
        assertEquals(expected, actual)
    }

    // A card gone with its page hands the keyboard's focus to the new page's first card; a button keeps its own.
    @Test
    fun `only page down or page up turning to another page from under a focused card takes the card away`() {
        // Given
        val paging = Paging().apply { counted(2) }
        val expected = 1

        // When
        paging.turn(1, byKey = true)
        paging.focusedRow = 0
        paging.turn(1, byKey = true)
        paging.turn(-1)
        paging.turn(1, byKey = true)
        val actual = paging.cardsGone

        // Then
        assertEquals(expected, actual)
    }

    private data class Case(val name: String, val heights: List<Int>, val expected: List<IntRange>)

    private companion object {
        const val ROOM = 500
        const val GAP = 16
    }
}
