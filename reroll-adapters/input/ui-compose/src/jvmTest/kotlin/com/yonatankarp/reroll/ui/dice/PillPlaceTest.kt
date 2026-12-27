package com.yonatankarp.reroll.ui.dice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals

// Where the dice's pill stands on a board 400 by 300: under the dice where nothing is there, else at the nearest place
// that covers no token nor zoom button, else at the nearest that covers no zoom button, else under the dice.
class PillPlaceTest {
    private val board = Size(400f, 300f)
    private val pill = Size(200f, 40f)
    private val underTheDice = Offset(100f, 160f)
    private val theDice = Rect(150f, 60f, 250f, 150f)

    @Test
    fun `the pill stands under the dice where nothing is there`() {
        // Given
        val expected = underTheDice

        // When
        val actual = pillAt(board, pill, underTheDice, listOf(theDice), emptyList(), STEP)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pill steps down past a token under the dice`() {
        // Given
        val aToken = Rect(180f, 160f, 220f, 200f)
        val expected = Offset(100f, 200f)

        // When
        val actual = pillAt(board, pill, underTheDice, listOf(theDice), listOf(aToken), STEP)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pill steps aside from a token when stepping down would take it further`() {
        // Given
        val aToken = Rect(100f, 160f, 140f, 300f)
        val expected = Offset(140f, 160f)

        // When
        val actual = pillAt(board, pill, underTheDice, listOf(theDice), listOf(aToken), STEP)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where every place covers a token the pill keeps clear of the zoom buttons alone`() {
        // Given
        val tokensEverywhere = listOf(Rect(0f, 0f, 400f, 300f))
        val zooms = Rect(0f, 160f, 400f, 300f)
        val expected = Offset(100f, 120f)

        // When
        val actual = pillAt(board, pill, underTheDice, listOf(zooms), tokensEverywhere, STEP)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where every place covers a zoom button the pill stands under the dice`() {
        // Given
        val zoomsEverywhere = listOf(Rect(0f, 0f, 400f, 300f))
        val expected = underTheDice

        // When
        val actual = pillAt(board, pill, underTheDice, zoomsEverywhere, emptyList(), STEP)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pill stays inside the board when under the dice runs off its foot`() {
        // Given
        val offTheFoot = Offset(100f, 290f)
        val expected = Offset(100f, 260f)

        // When
        val actual = pillAt(board, pill, offTheFoot, emptyList(), emptyList(), STEP)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val STEP = 10f
    }
}
