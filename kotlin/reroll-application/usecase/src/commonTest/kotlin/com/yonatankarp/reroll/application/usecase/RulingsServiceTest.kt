package com.yonatankarp.reroll.application.usecase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RulingsServiceTest {
    private val book = "# Answers\n\n## Is Hush loud?\n\nNo.\n\n### Why\n\nQuiet.\n\n## Is Gloom dark?\n\nYes."

    @Test
    fun `a ruling's part runs to the next heading at its level or higher`() {
        assertEquals("## Is Hush loud?\n\nNo.\n\n### Why\n\nQuiet.", headingPart(book, "Is Hush loud?"))
    }

    @Test
    fun `a heading the book does not have is no part of it`() {
        assertNull(headingPart(book, "Is Murk wet?"))
    }
}
