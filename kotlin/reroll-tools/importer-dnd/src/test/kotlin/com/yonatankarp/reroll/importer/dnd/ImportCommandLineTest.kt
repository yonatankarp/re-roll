package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// What the importer's command line takes, and what it refuses.
class ImportCommandLineTest {
    @Test
    fun `the books folder is books unless one is named`() {
        // Given
        val commandLine = ImportCommandLine(StringBuilder(), StringBuilder())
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
    fun `no command an unknown one an unknown option and an option with no value are told how it is used and exit 2`() {
        // Given
        val told = StringBuilder()
        val commandLine = ImportCommandLine(StringBuilder(), told)
        val expected = listOf(2, 2, 2, 2, 2, 2) to 6

        // When
        val codes = listOf(
            emptyList(),
            listOf("summon"),
            listOf("glossary", "--books"),
            listOf("glossary", "--books", "--all"),
            listOf("glossary", "--colour", "red"),
            listOf("library", "--input"),
        ).map { commandLine.run(it) }
        val actual = codes to told.lines().count { it.startsWith("Usage: import <command> [--books <folder>]") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a command not ported yet is refused with exit 2`() {
        // Given
        val told = StringBuilder()
        val expected = 2 to "glossary is not ported yet.\n"

        // When
        val actual = ImportCommandLine(StringBuilder(), told).run(listOf("glossary")) to told.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `parse monsters is refused with exit 2 until the run's spells can be read`() {
        // Given
        val told = StringBuilder()
        val expected = 2 to "parse monsters needs the run's spells, read through a spell book that is not ported yet.\n"

        // When
        val actual = ImportCommandLine(StringBuilder(), told).run(listOf("parse", "--kind", "monsters", "--plugin", "a-book")) to told.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `parse of a kind with no parser is refused with exit 2`() {
        // Given
        val told = StringBuilder()
        val expected = 2 to "System dnd5.5e can't parse \"tables\" yet\n"

        // When
        val actual = ImportCommandLine(StringBuilder(), told).run(listOf("parse", "--kind", "tables", "--plugin", "a-book")) to told.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `options are read with or without an equals sign and defaults fill those not given`() {
        // Given
        val commandLine = ImportCommandLine(StringBuilder(), StringBuilder())
        val expected = mapOf("system" to "dnd5.5e", "requires" to "phb", "server" to "http://127.0.0.1:8181", "plugin" to "a-book") to
            setOf("all", "dry-run")

        // When
        val invocation = commandLine.invocationOf(listOf("--all", "approve", "--requires=phb", "--plugin", "a-book", "--dry-run"))
        val actual = invocation?.options to invocation?.flags

        // Then
        assertEquals(expected, actual)
    }
}
