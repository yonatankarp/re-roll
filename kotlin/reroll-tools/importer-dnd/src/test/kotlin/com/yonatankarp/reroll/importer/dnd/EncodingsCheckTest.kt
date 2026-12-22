package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The draft command's check of a book's encodings, which writes nothing.
class EncodingsCheckTest {
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/encodings")

    // A books folder holding the [book]'s rules files for some of its spells.
    private fun aBooksFolder(book: String): File {
        val books = createTempDirectory("check").toFile().resolve("books")
        fixtures.resolve("check/rules").copyRecursively(books.resolve("rules/$book/spells"))
        return books
    }

    private fun check(books: File, book: String, encodings: File, input: File, vararg flags: String): Triple<Int, String, List<String>> {
        val out = StringBuilder()
        val code = ImportCommandLine(out, StringBuilder()).run(
            listOf("draft", "--check", "--books", books.path, "--plugin", book, "--kind", "spells", "--encodings", encodings.path, "--input", input.path) +
                flags,
        )
        return Triple(code, out.toString(), books.walkTopDown().filter { it.isFile && "import" in it.path }.map { it.name }.toList())
    }

    @Test
    fun `each problem with a book's encodings is told with the counts and none is drafted`() {
        // Given
        val books = aBooksFolder("ember-spells")
        val expected = Triple(1, fixtures.resolve("check/out.txt").readText(), emptyList<String>())

        // When
        val actual = check(books, "ember-spells", fixtures.resolve("check/encodings.json"), fixtures.resolve("ember-spells.txt"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `encodings with no problem pass`() {
        // Given
        val books = aBooksFolder("clean")
        val text = fixtures.resolve("ember-spells.txt").readText()
        val input = books.resolve("one.txt").apply { writeText(text.substring(0, text.indexOf("Hissing Rebuke"))) }
        val expected = Triple(0, fixtures.resolve("check/clean.out.txt").readText(), emptyList<String>())

        // When
        val actual = check(books, "clean", fixtures.resolve("check/clean.encodings.json"), input)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shown each spell that passed is told as it plays with its scaling and the slugs with no key are named`() {
        // Given
        val books = aBooksFolder("ember-spells")
        val expected = Triple(1, fixtures.resolve("check/out.show.txt").readText(), emptyList<String>())

        // When
        val actual = check(books, "ember-spells", fixtures.resolve("check/encodings.json"), fixtures.resolve("ember-spells.txt"), "--show")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shown encodings with no problem and every spell keyed name no slugs`() {
        // Given
        val books = aBooksFolder("clean")
        val text = fixtures.resolve("ember-spells.txt").readText()
        val input = books.resolve("one.txt").apply { writeText(text.substring(0, text.indexOf("Hissing Rebuke"))) }
        val expected = Triple(0, fixtures.resolve("check/clean.out.show.txt").readText(), emptyList<String>())

        // When
        val actual = check(books, "clean", fixtures.resolve("check/clean.encodings.json"), input, "--show")

        // Then
        assertEquals(expected, actual)
    }
}
