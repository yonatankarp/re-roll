package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.coverOn
import kotlin.test.Test
import kotlin.test.assertEquals

// A map is drawn with @ on the attacker, # on a wall, h on half cover, t on three-quarters cover and c on a creature.
// The cover each square has from the attacker is drawn in its place: 0 none, 2 half, 5 three-quarters, T total.
class CoverTest {
    @Test
    fun `cover goes from none to total and adds to armor class unless it is total`() {
        // Given
        val expected = listOf("None" to 0, "Half" to 2, "ThreeQuarters" to 5, "Total" to 0)

        // When
        val actual = Cover.entries.map { it.name to it.acBonus }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open field gives no cover`() {
        // Given
        val map = listOf(
            "@...",
            "....",
            "....",
        )
        val expected = listOf(
            "0000",
            "0000",
            "0000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall beside the attacker gives half cover to the squares behind it`() {
        // Given
        val map = listOf(
            "@#..",
            "....",
            "....",
        )
        val expected = listOf(
            "0022",
            "0000",
            "0000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each of two walls gives half cover to the square behind it`() {
        // Given
        val map = listOf(
            "@.#.",
            "....",
            "..#.",
        )
        val expected = listOf(
            "0002",
            "0000",
            "0002",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square diagonally behind a pillar has three-quarters cover and the squares beside it half`() {
        // Given
        val map = listOf(
            ".....",
            "..#..",
            ".@...",
            "..#..",
            ".....",
        )
        val expected = listOf(
            "00252",
            "00020",
            "00000",
            "00020",
            "00252",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half cover squares give half cover to the squares behind them`() {
        // Given
        val map = listOf(
            "@.h..",
            ".....",
            "..h..",
            ".....",
        )
        val expected = listOf(
            "00022",
            "00002",
            "00020",
            "00222",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three-quarters cover squares give three-quarters cover to the squares behind them`() {
        // Given
        val map = listOf(
            "@.t..",
            ".....",
            "..t..",
            ".....",
        )
        val expected = listOf(
            "00055",
            "00005",
            "00050",
            "00555",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature in the way gives half cover to the squares behind it`() {
        // Given
        val map = listOf(
            "@.c..",
            ".....",
            "..c..",
            ".....",
        )
        val expected = listOf(
            "00022",
            "00002",
            "00020",
            "00222",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the most cover on a line counts among cover squares and a creature`() {
        // Given
        val map = listOf(
            "@.ht.",
            ".t.h.",
            "..c..",
            "h....",
        )
        val expected = listOf(
            "00025",
            "00502",
            "05555",
            "00555",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walls, cover squares and a creature together give each square the most of them`() {
        // Given
        val map = listOf(
            "@#h..",
            ".t#..",
            "..c#.",
            ".....",
        )
        val expected = listOf(
            "00222",
            "00522",
            "0555T",
            "00555",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker standing in a wall sees an open field`() {
        // Given
        val map = listOf(
            "W..",
            "...",
            "...",
        )
        val expected = listOf(
            "000",
            "000",
            "000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker standing in a wall has the wall beside it in its way`() {
        // Given
        val map = listOf(
            "W#.",
            "...",
            "...",
        )
        val expected = listOf(
            "002",
            "000",
            "000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }
}
