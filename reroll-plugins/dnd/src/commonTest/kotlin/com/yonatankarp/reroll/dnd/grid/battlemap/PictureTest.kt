package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

// Where a battle map lies on the picture it is cropped from, as the fog of war counts what the party saw: the
// picture's name and cell size, and the cell its 0, 0 falls on.

class PictureTest {
    @Test
    fun `the road's map names its picture and its cells of 100 pixels`() {
        // Given
        val expected = "assets/road-map.webp@100x100"

        // When
        val actual = Picture.of("assets/road-map.webp", Picture.Crop(0, 0, 1600, 1100), 16, 11).id.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map cropped from the picture's corner starts on its first cell`() {
        // Given
        val expected = Square(0, 0)

        // When
        val actual = Picture.of("assets/road-map.webp", Picture.Crop(0, 0, 1600, 1100), 16, 11).corner

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map cropped 200 pixels right and 100 down starts 2 cells right and 1 down`() {
        // Given
        val expected = Square(2, 1)

        // When
        val actual = Picture.of("test.webp", Picture.Crop(200, 100, 1200, 700), 12, 7).corner

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crop starting half a cell in starts on the next cell`() {
        // Given
        val expected = Square(2, 0)

        // When
        val actual = Picture.of("test.webp", Picture.Crop(150, 0, 1200, 700), 12, 7).corner

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cells of 104 and a sixth pixels are named as 104`() {
        // Given
        val expected = "test.webp@104x100"

        // When
        val actual = Picture.of("test.webp", Picture.Crop(0, 0, 1250, 700), 12, 7).id.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crop can't start outside its picture nor be empty`() {
        // Given
        val expected = listOf(
            "A crop starts inside its picture, not at -1, 0", "A crop starts inside its picture, not at 0, -1",
            "A crop is at least 1 by 1, not 0 by 5", "A crop is at least 1 by 1, not 5 by 0",
        )

        // When
        val actual = listOf(
            { Picture.Crop(-1, 0, 5, 5) }, { Picture.Crop(0, -1, 5, 5) }, { Picture.Crop(0, 0, 0, 5) },
            { Picture.Crop(0, 0, 5, 0) },
        ).map { assertFailsWith<IllegalArgumentException> { it() }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map of cells twice as tall as they are wide counts its corner down in its own cells`() {
        // Given
        val expected = Square(2, 1)

        // When
        val actual = Picture.of("test.webp", Picture.Crop(100, 100, 600, 700), 12, 7).corner

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `maps cropped from two places of one picture are not the same picture`() {
        // Given
        val expected = Picture.of("test.webp", Picture.Crop(0, 0, 1200, 700), 12, 7)

        // When
        val actual = Picture.of("test.webp", Picture.Crop(100, 0, 1200, 700), 12, 7)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `maps cropped alike from two pictures are not the same picture`() {
        // Given
        val expected = Picture.of("test.webp", Picture.Crop(0, 0, 1200, 700), 12, 7)

        // When
        val actual = Picture.of("other.webp", Picture.Crop(0, 0, 1200, 700), 12, 7)

        // Then
        assertNotEquals(expected, actual)
    }
}
