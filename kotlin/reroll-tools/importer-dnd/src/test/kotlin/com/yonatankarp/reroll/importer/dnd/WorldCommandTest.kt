package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The world step over a made-up shelf: lore, rulings, families, lairs, text kinds and skills drafted, with their indexes.
class WorldCommandTest {
    private val fixture = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/world/command")

    // The made-up shelf copied as a books folder.
    private fun shelfBefore(): File = createTempDirectory("shelf").toFile().resolve("books").also { fixture.resolve("before/content").copyRecursively(it) }

    // Every file under a folder, by its path inside it, with its text.
    private fun filesOf(folder: File): Map<String, String> =
        folder.walk().filter { it.isFile }.associate { it.relativeTo(folder).invariantSeparatorsPath to it.readText() }

    // Lore into a world plugin that exists and into two made, each book's manifest requiring its new one, a long text
    // unfolded; rulings with what they rule on (a question's, an erratum's of a book by its title or by another name, an
    // unheld book's none) and a ruling book's index; a family's members, by its stat blocks, its list or the coverage
    // file, a required book's only; a family another book owns, written before or drafted, skipped and listed as that
    // family; a family with none told; lairs' owners, by name or under a family, those printing in-lair numbers; links
    // to another book's sections; a section's kind; the skills of the fuller table, one written before kept; a keyed
    // area with no place and a book with no rules plugin told; and the summary: the tree and the lines the old command
    // wrote over the same shelf.
    @Test
    fun `the world step writes the shelf and tells it as the old command did`() {
        // Given
        val shelf = shelfBefore()
        val out = StringBuilder()
        val told = StringBuilder()
        val expected = Triple(0, fixture.resolve("out.txt").readText(), fixture.resolve("err.txt").readText()) to filesOf(fixture.resolve("after/content"))

        // When
        val code = ImportCommandLine(out, told).run(listOf("world", "--books", shelf.path))
        val actual = Triple(code, out.toString(), told.toString()) to filesOf(shelf)

        // Then
        assertEquals(expected, actual)
    }

    // A deliberate difference: the old step failed on a rules manifest that requires nothing; it gains the list.
    @Test
    fun `a book's manifest that requires nothing comes to require its new world plugin`() {
        // Given
        val shelf = shelfBefore()
        val manifest = shelf.resolve("rules/dusk/plugin.yaml")
        manifest.writeText("id: dusk\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n")
        val expected = "id: dusk\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\nrequires:\n  - plugin: dusk-world\n    version: ^1\n"

        // When
        val _ = ImportCommandLine(StringBuilder(), StringBuilder()).run(listOf("world", "--books", shelf.path))
        val actual = manifest.readText()

        // Then
        assertEquals(expected, actual)
    }
}
