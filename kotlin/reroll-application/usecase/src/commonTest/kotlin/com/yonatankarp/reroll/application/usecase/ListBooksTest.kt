package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Bookcase
import com.yonatankarp.reroll.application.fixtures.aTornBook
import com.yonatankarp.reroll.application.fixtures.anOpenedBook
import kotlin.test.Test
import kotlin.test.assertEquals

class ListBooksTest {
    @Test
    fun `the books shipped with the rules come first and the players own follow by title`() {
        // Given
        val handbook = anOpenedBook("handbook", "Player’s Handbook")
        val atlas = anOpenedBook("atlas", "an Atlas of the Coast")
        val reference = anOpenedBook("srd52", "System Reference Document 5.2.1", licence = "CC BY 4.0")
        val expected = listOf(reference, atlas, handbook)

        // When
        val actual = ListBooksService(Bookcase(listOf(handbook, atlas, reference))).list()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book that cannot be opened is listed after those that can`() {
        // Given
        val torn = aTornBook("my-homebrew")
        val handbook = anOpenedBook("handbook", "Player’s Handbook")
        val expected = listOf(handbook, torn)

        // When
        val actual = ListBooksService(Bookcase(listOf(torn, handbook))).list()

        // Then
        assertEquals(expected, actual)
    }
}
