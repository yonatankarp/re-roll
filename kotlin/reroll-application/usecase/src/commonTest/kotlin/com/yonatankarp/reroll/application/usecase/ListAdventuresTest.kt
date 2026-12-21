package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.aShelfOfTitles
import kotlin.test.Test
import kotlin.test.assertEquals

class ListAdventuresTest {
    @Test
    fun `the adventures are listed by title whatever order the shelf holds them in`() {
        // Given
        val shelf = aShelfOfTitles(
            "haunted-house" to "The House on Mere Lane",
            "stray" to "Stray Keys",
            "goblin-ambush" to "Ambush on the Old Road",
        )
        val expected = listOf("goblin-ambush", "stray", "haunted-house")

        // When
        val actual = ListAdventuresService(shelf)().map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a title in capitals comes before one in small letters`() {
        // Given
        val shelf = aShelfOfTitles("lower" to "alpha", "upper" to "Beta", "ranged" to "Ranged")
        val expected = listOf("upper", "ranged", "lower")

        // When
        val actual = ListAdventuresService(shelf)().map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adventures of one title are listed by id`() {
        // Given
        val shelf = aShelfOfTitles("twin-b" to "Twin", "alpha" to "Zeal", "twin-a" to "Twin")
        val expected = listOf("twin-a", "twin-b", "alpha")

        // When
        val actual = ListAdventuresService(shelf)().map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `listing the adventures reads the shelf once`() {
        // Given
        val shelf = aShelfOfTitles("lighthouse" to "The Lighthouse", "parlour" to "The Parlour")
        val expected = 1

        // When
        ListAdventuresService(shelf)()
        val actual = shelf.listed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the folders of adventures that are links elsewhere are the content's roots outside`() {
        // Given
        val shelf = Shelf(emptyList(), emptyMap(), outside = listOf("books"))
        val expected = listOf("books")

        // When
        val actual = ListAdventuresService(shelf).rootsOutside()

        // Then
        assertEquals(expected, actual)
    }
}
