package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The glossary command: which book's entity explains each of D&D's rules terms, over a made-up shelf.
class GlossaryCommandTest {
    private val fixture = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/glossary/command")

    private fun booksBefore(): File = createTempDirectory("books").toFile().also {
        fixture.resolve("before").copyRecursively(it)
        it.resolve("library").mkdirs()
    }

    // D&D's terms from its four books best first, a condition two books explain taken from the better, a creature type
    // from the book its term names, a skill whose first book lists no heading taken from a later one, a heading with no
    // section missing, and a spell's folder and a book none of them names left out: the file and the line the old
    // command wrote over the same shelf.
    @Test
    fun `the glossary is written and told as the old command did`() {
        // Given
        val books = booksBefore()
        val out = StringBuilder()
        val told = StringBuilder()
        val expected = Triple(0, fixture.resolve("summary.txt").readText(), "") to fixture.resolve("glossary.json").readText()

        // When
        val code = ImportCommandLine(out, told).run(listOf("glossary", "--books", books.path))
        val actual = Triple(code, out.toString(), told.toString()) to books.resolve("library/glossary.json").readText()

        // Then
        assertEquals(expected, actual)
    }
}
