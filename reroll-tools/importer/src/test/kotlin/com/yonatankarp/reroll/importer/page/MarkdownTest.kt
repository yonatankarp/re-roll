package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals

// Tables and quotes written as Markdown.
class MarkdownTest {
    @Test
    fun `a table with no rows is one empty cell wide`() {
        // Given
        val expected = "|  |\n| --- |"

        // When
        val actual = tableMarkdown(emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every row is as wide as the widest the head included`() {
        // Given
        val expected = "| Roll |  |  |\n| --- | --- | --- |\n| 1 | Ash | Smoke |"

        // When
        val actual = tableMarkdown(listOf(listOf("Roll"), listOf("1", "Ash", "Smoke")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a quoted table quotes its caption the gap and every row`() {
        // Given
        val omens = Block.Table("Omens", listOf(listOf("d4", "Omen"), listOf("1", "A crow")), quote = true)
        val expected = "> **Omens**\n> \n> | d4 | Omen |\n> | --- | --- |\n> | 1 | A crow |"

        // When
        val actual = render(omens)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table with no caption and no rows is nothing`() {
        // Given
        val expected = ""

        // When
        val actual = render(Block.Table("", emptyList(), quote = false))

        // Then
        assertEquals(expected, actual)
    }

    // The mark opens each read-aloud quote once, a table's included; a sidebar's quote and plain text get none.
    @Test
    fun `a read-aloud quote opens with the mark and a sidebar's does not`() {
        // Given
        val blocks = listOf(
            Block.Paragraph("Rain.\nWind.", quote = true, readAloud = true),
            Block.ListItem("- Moss", quote = true, readAloud = true),
            Block.Table("Omens", listOf(listOf("d4")), quote = true, readAloud = true),
            Block.Paragraph("Rule.", quote = true),
            Block.Paragraph("Plain.", quote = false),
        )
        val expected = listOf(
            "> [!read-aloud]\n> Rain.\n> Wind.",
            "> [!read-aloud]\n> - Moss",
            "> [!read-aloud]\n> **Omens**\n> \n> | d4 |\n> | --- |",
            "> Rule.",
            "Plain.",
        )

        // When
        val actual = blocks.map(::render)

        // Then
        assertEquals(expected, actual)
    }
}
