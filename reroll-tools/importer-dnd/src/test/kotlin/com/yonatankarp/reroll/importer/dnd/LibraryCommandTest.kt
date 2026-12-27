package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.yaml.library.headingsOf
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The library command: a saved page written as its library, one Markdown file per section and an index.
class LibraryCommandTest {
    private val testing = File(System.getProperty("reroll.repository"), "kotlin/testing/importer")

    private fun filesOf(folder: File): Map<String, String> =
        folder.listFiles().orEmpty().sortedBy { it.name }.associate { it.name to it.readText() }

    private fun library(books: File, book: String, out: StringBuilder = StringBuilder()): Int = ImportCommandLine(out, StringBuilder())
        .run(listOf("library", "--plugin", book, "--input", testing.resolve("pages/$book.html").path, "--books", books.path))

    // A monster, a spell and a magic item told by their wording, the rest by their paths; a heading with no words under
    // it left out, its title in the paths below; slugs with accents taken off, cut at 48, or none at all.
    @Test
    fun `a page is written as its sections and its index`() {
        // Given
        val books = createTempDirectory("books").toFile()
        val expected = filesOf(testing.resolve("library/ashfall-bestiary"))

        // When
        library(books, "ashfall-bestiary")
        val actual = filesOf(books.resolve("library/ashfall-bestiary"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the command tells the sections words and kinds it wrote`() {
        // Given
        val out = StringBuilder()
        val expected = 0 to testing.resolve("library/ashfall-bestiary.out.txt").readText()

        // When
        val actual = library(createTempDirectory("books").toFile(), "ashfall-bestiary", out) to out.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a library written again replaces the book's own folder and no other`() {
        // Given
        val books = createTempDirectory("books").toFile()
        val stale = books.resolve("library/mirefen-hollow/0099-gone.md").apply { parentFile.mkdirs() }.apply { writeText("old") }
        val other = books.resolve("library/another-book/0001-kept.md").apply { parentFile.mkdirs() }.apply { writeText("kept") }
        val expected = false to true

        // When
        library(books, "mirefen-hollow")
        val actual = stale.exists() to other.exists()

        // Then
        assertEquals(expected, actual)
    }

    // The world step writes its indexes and rulings into the library's folder; saving the page again must keep them.
    @Test
    fun `a library written again keeps the indexes and rulings the world step wrote beside it`() {
        // Given
        val folder = books().resolve("library/mirefen-hollow").apply { mkdirs() }
        val kept = listOf("kinds.json", "links.json", "rulings.json").associateWith { "{\"$it\":1}\n" }
        kept.forEach { (name, text) -> folder.resolve(name).writeText(text) }

        // When
        library(folder.parentFile.parentFile, "mirefen-hollow")
        val actual = kept.keys.associateWith { folder.resolve(it).takeIf(File::isFile)?.readText() }

        // Then
        assertEquals(kept, actual)
    }

    private fun books(): File = createTempDirectory("books").toFile()

    @Test
    fun `a plugin id that is not lower case letters digits and dashes is refused`() {
        // Given
        val books = createTempDirectory("books").toFile()
        val expected = 2 to false

        // When
        val actual = library(books, "Ashfall") to books.resolve("library").exists()

        // Then
        assertEquals(expected, actual)
    }

    // The coverage check reads each file's headings: a section's first heading, and those below the cut it keeps.
    @Test
    fun `the coverage reader reads the headings of the library written`() {
        // Given
        val books = createTempDirectory("books").toFile()
        val expected = listOf(
            "0002-cinder-hound.md" to "Cinder Hound", "0002-cinder-hound.md" to "Actions",
            "0003-ember-veil.md" to "Ember Veil", "0004-soot-lantern.md" to "Soot Lantern",
            "0005-the-grey-matron.md" to "The Grey Matron", "0006-arrival.md" to "Arrival",
            "0007-sere-crossing-ou-l-on-paie-le-peage-des-cendres-.md" to
                "Séré Crossing — Où l’on Paie le Péage des Cendres et Plus Encore",
            "0008-section.md" to "~~~", "0009-appendix-tables.md" to "Appendix: Tables", "0009-appendix-tables.md" to "Ember Winds",
        )

        // When
        library(books, "ashfall-bestiary")
        val actual = filesOf(books.resolve("library/ashfall-bestiary")).filterKeys { it.endsWith(".md") }
            .flatMap { (name, text) -> headingsOf("ashfall-bestiary", name, text).map { name to it.text } }

        // Then
        assertEquals(expected, actual)
    }
}
