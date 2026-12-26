package com.yonatankarp.reroll.yaml.library

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's title written as a folder's name is set as a reader would write it; one written for readers is kept.
class BookTitleTest {
    @Test
    fun `a title is set as a reader would write it where it reads as a folders name`() {
        // Given
        val titles = listOf(
            // written, expected
            "Project_Lamordia" to "Project Lamordia",
            "fixture tome" to "Fixture Tome",
            "torn-tome" to "Torn-tome",
            "Player’s Handbook" to "Player’s Handbook",
        )
        val expected = titles.map { it.second }

        // When
        val actual = titles.map { bookTitle(it.first) }

        // Then
        assertEquals(expected, actual)
    }
}
