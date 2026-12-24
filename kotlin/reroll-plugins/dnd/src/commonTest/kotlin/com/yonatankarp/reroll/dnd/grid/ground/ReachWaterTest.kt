package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.aMoveOn
import kotlin.test.Test
import kotlin.test.assertEquals

// A move is drawn on its map: @ the mover, w shallow water, W deep water, ~ difficult terrain. What it reaches is drawn
// over the map as the 5-foot steps spent to end on each square: 1 for 5 feet, 2 for 10.
class ReachWaterTest {
    @Test
    fun `wading into shallow water costs double as difficult terrain does`() {
        // Given
        val map = listOf("@ww.")
        val expected = listOf("@245")

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `swimming in deep water with no swim speed costs a foot more for each foot`() {
        // Given
        val map = listOf("@WW.")
        val expected = listOf("@245")

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `swimming in deep water that is also difficult terrain costs two feet more for each foot`() {
        // Given
        val map = listOf("@W.")
        val expected = listOf("@34")

        // When
        val actual = aMoveOn(map, feet = 30, alsoDifficult = setOf(Square(1, 0))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swimmer swims deep water at the cost it walks open ground`() {
        // Given
        val map = listOf("@WW.")
        val expected = listOf("@123")

        // When
        val actual = aMoveOn(map, feet = 30, swim = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swimmer still wades through shallow water at double the cost`() {
        // Given
        val map = listOf("@w.")
        val expected = listOf("@23")

        // When
        val actual = aMoveOn(map, feet = 30, swim = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swimmer in difficult deep water pays only the difficult terrain's double`() {
        // Given
        val map = listOf("@W.")
        val expected = listOf("@23")

        // When
        val actual = aMoveOn(map, feet = 30, swim = 30, alsoDifficult = setOf(Square(1, 0))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swimmer swims past its walking speed but cannot walk out of the water once it has`() {
        // Given
        val map = listOf("@WWWW.")
        val expected = listOf("@1234.")

        // When
        val actual = aMoveOn(map, feet = 5, swim = 40).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swimmer walks out of the water while what it has moved is within its walking speed`() {
        // Given
        val map = listOf("@W..")
        val expected = listOf("@12.")

        // When
        val actual = aMoveOn(map, feet = 10, swim = 40).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slow swimmer swims only as far as its swim speed less what it has walked`() {
        // Given
        val map = listOf("@.WWW")
        val expected = listOf("@12WW")

        // When
        val actual = aMoveOn(map, feet = 30, swim = 10).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walker with no swim speed swims only within its walking speed`() {
        // Given
        val map = listOf("@WWW")
        val expected = listOf("@24W")

        // When
        val actual = aMoveOn(map, feet = 20).spent()

        // Then
        assertEquals(expected, actual)
    }
}
