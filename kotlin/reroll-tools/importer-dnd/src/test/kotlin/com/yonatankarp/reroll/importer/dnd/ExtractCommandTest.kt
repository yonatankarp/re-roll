package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The extract command: a book's spells as the plain text they are split and drafted from.
class ExtractCommandTest {
    private val pages = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/pages")

    private fun run(vararg args: String, out: StringBuilder = StringBuilder(), err: StringBuilder = StringBuilder()): Int =
        ImportCommandLine(out, err).run(listOf("extract") + args)

    // Each 2024 spell block with the lines after it, a stat block's title inside a spell passed over, a plain group
    // that holds a Casting Time and not one that does not, and 2014 spells headed as a newer book heads them, their
    // classes from a list of links, a list of lines and a table, a ritual told.
    @Test
    fun `a page's spells are written as plain text`() {
        // Given
        val output = createTempDirectory("spells").toFile().resolve("cinder.txt")
        val out = StringBuilder()
        val expected = Triple(0, "Wrote ${output.path}\n", pages.resolve("cinder-grimoire.spells.txt").readText())

        // When
        val code = run("--kind", "spells", "--input", pages.resolve("cinder-grimoire.html").path, "--output", output.path, out = out)
        val actual = Triple(code, out.toString(), output.readText())

        // Then
        assertEquals(expected, actual)
    }

    // A book whose saved page is gone is read from its library: the page made again keeps the 2014 spells and the
    // lists written as lines, not the 2024 blocks' look or the lists' links.
    @Test
    fun `a book's spells are read from its library where its page is gone`() {
        // Given
        val books = createTempDirectory("books").toFile()
        ImportCommandLine(StringBuilder(), StringBuilder())
            .run(listOf("library", "--plugin", "cinder-grimoire", "--input", pages.resolve("cinder-grimoire.html").path, "--books", books.path))
        val output = books.resolve("cinder.txt")
        val expected = pages.resolve("cinder-grimoire.library-spells.txt").readText()

        // When
        run("--kind", "spells", "--library", "cinder-grimoire", "--output", output.path, "--books", books.path)
        val actual = output.readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no output no folder kind or no page is told how it is used and a page that cannot be read exits 1`() {
        // Given
        val err = StringBuilder()
        val missing = createTempDirectory("spells").toFile().resolve("absent.html").path
        val expected = listOf(2, 2, 2, 1) to "Can't read $missing\n"

        // When
        val codes = listOf(
            run("--kind", "spells", "--input", missing),
            run("--input", missing, "--output", "out.txt"),
            run("--kind", "spells", "--output", "out.txt"),
            run("--kind", "spells", "--input", missing, "--output", "out.txt", err = err),
        )
        val actual = codes to err.toString()

        // Then
        assertEquals(expected, actual)
    }
}
