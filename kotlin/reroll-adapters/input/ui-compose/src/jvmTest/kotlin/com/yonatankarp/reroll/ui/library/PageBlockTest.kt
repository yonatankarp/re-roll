package com.yonatankarp.reroll.ui.library

import com.yonatankarp.reroll.ui.library.PageBlock.Heading
import com.yonatankarp.reroll.ui.library.PageBlock.Item
import com.yonatankarp.reroll.ui.library.PageBlock.Paragraph
import com.yonatankarp.reroll.ui.library.PageBlock.Run
import kotlin.test.Test
import kotlin.test.assertEquals

// A section's Markdown set as the library's page: made-up sections in the shapes the libraries write.
class PageBlockTest {
    @Test
    fun `the heading the page is headed by already is left out`() {
        // Given
        val markdown = "### Hush\n\nA quiet word."
        val expected = listOf(Paragraph(listOf(Run("A quiet word."))))

        // When
        val actual = pageOf(markdown, "Hush")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading inside the section is kept with its marks taken off`() {
        // Given
        val markdown = "### Hush\n\nA quiet word.\n#### *Loud* Words\nNone."
        val expected = listOf(Paragraph(listOf(Run("A quiet word."))), Heading("Loud Words"), Paragraph(listOf(Run("None."))))

        // When
        val actual = pageOf(markdown, "Hush")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section opening under another heading keeps it`() {
        // Given
        val markdown = "### Gloom\n\nDark."
        val expected = listOf(Heading("Gloom"), Paragraph(listOf(Run("Dark."))))

        // When
        val actual = pageOf(markdown, "Hush")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the lines of a paragraph run on as one`() {
        // Given
        val markdown = "A quiet\n  word."
        val expected = listOf(Paragraph(listOf(Run("A quiet word."))))

        // When
        val actual = pageOf(markdown, "Hush")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one two and three marks set words italic bold and both`() {
        // Given
        val markdown = "*Soft.* **Hard.** ***Run-in.*** rest"
        val expected = listOf(
            Paragraph(
                listOf(
                    Run("Soft.", italic = true), Run(" "), Run("Hard.", bold = true), Run(" "),
                    Run("Run-in.", bold = true, italic = true), Run(" rest"),
                ),
            ),
        )

        // When
        val actual = pageOf(markdown, "Hush")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark not hugging words is printed as it is`() {
        // Given
        val markdown = "Two * three"
        val expected = listOf(Paragraph(listOf(Run("Two * three"))))

        // When
        val actual = pageOf(markdown, "Hush")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a list's lines are its items`() {
        // Given
        val markdown = "- one\n* **two**"
        val expected = listOf(Item(listOf(Run("one"))), Item(listOf(Run("two", bold = true))))

        // When
        val actual = pageOf(markdown, "Hush")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paragraph with a line that is not an item is a paragraph`() {
        // Given
        val markdown = "- one\ntwo"
        val expected = listOf(Paragraph(listOf(Run("- one two"))))

        // When
        val actual = pageOf(markdown, "Hush")

        // Then
        assertEquals(expected, actual)
    }
}
