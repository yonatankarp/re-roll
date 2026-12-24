package com.yonatankarp.reroll.importer.approve

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// Drafts approved into a rules plugin: copied, merged with hand edits, or kept.
class ApproveTest {
    private val approve = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/approve")

    private fun booksBefore(): File = createTempDirectory("books").toFile().also { approve.resolve("before").copyRecursively(it) }

    private fun filesOf(folder: File): Map<String, String> =
        folder.walkTopDown().filter { it.isFile }.associate { it.relativeTo(folder).invariantSeparatorsPath to it.readText() }.toSortedMap()

    private fun request(books: File, slugs: List<String>?, dryRun: Boolean = false, requires: List<String> = listOf("srd52")) =
        ApproveRequest(books, "dnd5.5e", "ashfall-bestiary", "monsters", slugs, requires, dryRun = dryRun)

    // A new entry is written whole; one that is its draft already is only recorded; one with hand edits and no base
    // is kept; one untouched since its base takes the draft; one both edited keeps the person's value as a conflict;
    // the manifest is written where there is none, and each draft approved recorded as the next base.
    @Test
    fun `every draft is approved into the rules plugin`() {
        // Given
        val books = booksBefore()
        val expected = filesOf(approve.resolve("after"))

        // When
        approveImport(request(books, slugs = null), ::reprinting)
        val actual = filesOf(books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `approving tells what was approved kept and in conflict`() {
        // Given
        val expected = ApproveResult(
            approved = listOf("cinder-hound", "grey-matron"),
            missing = emptyList(),
            merged = emptyList(),
            conflicts = listOf(ApproveConflict("ash-crawler", ".hp")),
            noBase = listOf("soot-wraith"),
        )

        // When
        val actual = approveImport(request(booksBefore(), slugs = null), ::reprinting)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dry run tells what it would do and writes nothing`() {
        // Given
        val books = booksBefore()
        val expected = ApproveResult(listOf("cinder-hound"), listOf("ghast"), emptyList(), emptyList(), emptyList()) to
            filesOf(approve.resolve("before"))

        // When
        val actual = approveImport(request(books, listOf("cinder-hound", "ghast"), dryRun = true), ::reprinting) to filesOf(books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin's own manifest is kept`() {
        // Given
        val books = booksBefore()
        val manifest = books.resolve("rules/ashfall-bestiary/plugin.yaml")
        val expected = "id: ashfall-bestiary\nkind: rules\nversion: 2.3.0\n"
        manifest.writeText(expected)

        // When
        approveImport(request(books, slugs = null), ::reprinting)
        val actual = manifest.readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest written for a book requiring several rules plugins requires each in the order named`() {
        // Given
        val books = booksBefore()
        val expected = approve.resolve("after/rules/ashfall-bestiary/plugin.yaml").readText()
            .replace("    version: ^1\n", "    version: ^1\n  - plugin: ember-handbook\n    version: ^1\n")

        // When
        approveImport(request(books, slugs = null, requires = listOf("srd52", "ember-handbook")), ::reprinting)
        val actual = books.resolve("rules/ashfall-bestiary/plugin.yaml").readText()

        // Then
        assertEquals(expected, actual)
    }
}
