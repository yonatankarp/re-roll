package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// What the importer's command line takes, and what it refuses.
class ImportCommandLineTest {
    @Test
    fun `the books folder is books unless one is named`() {
        // Given
        val commandLine = ImportCommandLine(StringBuilder())
        val expected = listOf(File("books"), File("copy/books"), File("other"))

        // When
        val actual = listOf(
            listOf("glossary"),
            listOf("glossary", "--books", "copy/books"),
            listOf("library", "--plugin", "a-book", "--books=other"),
        ).map { commandLine.invocationOf(it)?.books }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no command an unknown one and a books flag with no folder are told how it is used and exit 2`() {
        // Given
        val told = StringBuilder()
        val commandLine = ImportCommandLine(told)
        val expected = listOf(2, 2, 2, 2) to 4

        // When
        val codes = listOf(emptyList(), listOf("summon"), listOf("glossary", "--books"), listOf("glossary", "--books", "--all"))
            .map { commandLine.run(it) }
        val actual = codes to told.lines().count { it.startsWith("Usage: import <command> [--books <folder>]") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a command not ported yet is refused with exit 2`() {
        // Given
        val told = StringBuilder()
        val expected = 2 to "approve is not ported yet.\n"

        // When
        val actual = ImportCommandLine(told).run(listOf("approve", "--plugin", "a-book", "--all")) to told.toString()

        // Then
        assertEquals(expected, actual)
    }
}
