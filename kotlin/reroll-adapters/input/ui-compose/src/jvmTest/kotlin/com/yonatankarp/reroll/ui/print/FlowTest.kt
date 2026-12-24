package com.yonatankarp.reroll.ui.print

import com.yonatankarp.reroll.ui.print.Placed.Column
import com.yonatankarp.reroll.ui.print.Placed.Piece
import kotlin.test.Test
import kotlin.test.assertEquals

// A sheet's parts laid out on printed pages whose columns are 100 tall, with 4 between parts.
class FlowTest {
    private val tall = 100
    private val gap = 4

    @Test
    fun `a part across the page starts below the one before it`() {
        // Given
        val parts = listOf(Part.Across(30), Part.Across(20))
        val expected = listOf(
            Placed(0, Column.Across, 0, Piece.Whole(0)),
            Placed(0, Column.Across, 34, Piece.Whole(1)),
        )

        // When
        val actual = flow(parts, tall, gap)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part across the page that does not fit below what stands there starts the next page`() {
        // Given
        val parts = listOf(Part.Across(60), Part.Across(50))
        val expected = Placed(1, Column.Across, 0, Piece.Whole(1))

        // When
        val actual = flow(parts, tall, gap).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the columns start below the parts across the page`() {
        // Given
        val parts = listOf(Part.Across(30), Part.Run(5, listOf(10)))
        val expected = listOf(Placed(0, Column.Left, 34, Piece.Heading(1, false)), Placed(0, Column.Left, 39, Piece.Row(1, 0)))

        // When
        val actual = flow(parts, tall, gap).drop(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section that runs past the left column goes on in the right, its heading said again`() {
        // Given
        val parts = listOf(Part.Run(10, List(10) { 15 }))
        val expected = listOf(Placed(0, Column.Right, 0, Piece.Heading(0, true)), Placed(0, Column.Right, 10, Piece.Row(0, 6)))

        // When
        val actual = flow(parts, tall, gap).filter { it.column == Column.Right }.take(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section that runs past the right column goes on in the next page's left`() {
        // Given
        val parts = listOf(Part.Run(10, List(14) { 15 }))
        val expected = listOf(Placed(1, Column.Left, 0, Piece.Heading(0, true)), Placed(1, Column.Left, 10, Piece.Row(0, 12)))

        // When
        val actual = flow(parts, tall, gap).filter { it.page == 1 }.take(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row that does not fit below a tall band starts the next page rather than run off this one`() {
        // Given
        val parts = listOf(Part.Across(80), Part.Run(10, listOf(15)))
        val expected = listOf(Placed(1, Column.Left, 0, Piece.Heading(1, false)), Placed(1, Column.Left, 10, Piece.Row(1, 0)))

        // When
        val actual = flow(parts, tall, gap).drop(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading is never left at a column's foot without its first row`() {
        // Given
        val parts = listOf(Part.Run(10, List(5) { 15 }), Part.Run(10, listOf(15)))
        val expected = Placed(0, Column.Right, 0, Piece.Heading(1, false))

        // When
        val actual = flow(parts, tall, gap).first { it.piece == Piece.Heading(1, false) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the sections fill less than both columns they are shared out about evenly between them`() {
        // Given
        val parts = List(4) { Part.Run(10, listOf(10)) }
        val expected = listOf(Column.Left, Column.Left, Column.Right, Column.Right)

        // When
        val actual = flow(parts, tall, gap).filter { it.piece is Piece.Heading }.map { it.column }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the sections fill more than both columns the left is filled before the right`() {
        // Given
        val parts = List(8) { Part.Run(10, listOf(10)) }
        val expected = listOf(Column.Left, Column.Left, Column.Left, Column.Left, Column.Right, Column.Right, Column.Right, Column.Right)

        // When
        val actual = flow(parts, tall, gap).filter { it.piece is Piece.Heading }.map { it.column }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section with no rows takes no room`() {
        // Given
        val parts = listOf(Part.Run(10, emptyList()), Part.Run(10, listOf(10)))
        val expected = listOf(Placed(0, Column.Left, 0, Piece.Heading(1, false)), Placed(0, Column.Left, 10, Piece.Row(1, 0)))

        // When
        val actual = flow(parts, tall, gap)

        // Then
        assertEquals(expected, actual)
    }
}
