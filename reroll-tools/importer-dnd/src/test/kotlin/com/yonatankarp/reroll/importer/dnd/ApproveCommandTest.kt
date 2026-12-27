package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The approve command: drafts approved into the rules, and what came of it told.
class ApproveCommandTest {
    private val approve = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/approve")

    private fun booksBefore(): File = createTempDirectory("books").toFile().also { approve.resolve("before").copyRecursively(it) }

    private fun filesOf(folder: File): Map<String, String> =
        folder.walkTopDown().filter { it.isFile }.associate { it.relativeTo(folder).invariantSeparatorsPath to it.readText() }.toSortedMap()

    // The plugins' check made up for the tests: [issues] found, whatever the books hold.
    private fun run(books: File, vararg args: String, out: StringBuilder = StringBuilder(), err: StringBuilder = StringBuilder(), issues: List<String> = emptyList()): Int =
        ImportCommandLine(out, err, checkPack = { issues }).run(listOf("approve", "--plugin", "ashfall-bestiary", "--books", books.path) + args)

    @Test
    fun `approving tells what was approved kept and in conflict and that the plugins check clean`() {
        // Given
        val books = booksBefore()
        val out = StringBuilder()
        val expected = Triple(
            0,
            "Approved: 2\n" +
                "Kept as they are, with no earlier draft to merge against (pass --base): soot-wraith\n" +
                "Conflicts, where the hand edit was kept over the draft's change: 1\n" +
                "  ash-crawler .hp\n" +
                "check-pack: 0 issues\n",
            filesOf(approve.resolve("after")),
        )

        // When
        val actual = Triple(run(books, "--kind", "monsters", "--all", out = out), out.toString(), filesOf(books))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dry run tells what it would do and writes nothing`() {
        // Given
        val books = booksBefore()
        val out = StringBuilder()
        val expected = Triple(0, "Dry run: nothing written.\nApproved: 1\nNot found: ghast\n", filesOf(approve.resolve("before")))

        // When
        val actual = Triple(run(books, "--kind", "monsters", "--slugs", "cinder-hound,ghast", "--dry-run", out = out), out.toString(), filesOf(books))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `approving with no folder no slugs or another system is refused`() {
        // Given
        val books = booksBefore()
        val expected = listOf(2, 2, 2)

        // When
        val actual = listOf(
            run(books, "--all"),
            run(books, "--kind", "monsters"),
            run(books, "--kind", "monsters", "--all", "--system", "d6"),
        )

        // Then
        assertEquals(expected, actual)
    }

    // A manifest written naming a plugin that is none, or one twice, would leave the book unreadable.
    @Test
    fun `approving requiring something that is no plugin id or a plugin twice is refused writing nothing`() {
        // Given
        val books = booksBefore()
        val expected = listOf(2, 2, 2) to filesOf(approve.resolve("before"))

        // When
        val actual = listOf(
            run(books, "--kind", "monsters", "--all", "--requires", "srd52,"),
            run(books, "--kind", "monsters", "--all", "--requires", "srd52, ember-handbook"),
            run(books, "--kind", "monsters", "--all", "--requires", "srd52,srd52"),
        ) to filesOf(books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `approving requiring several rules plugins writes each into the manifest in the order named`() {
        // Given
        val books = booksBefore()
        val expected = approve.resolve("after/rules/ashfall-bestiary/plugin.yaml").readText()
            .replace("    version: ^1\n", "    version: ^1\n  - plugin: ember-handbook\n    version: ^1\n")

        // When
        run(books, "--kind", "monsters", "--all", "--requires", "srd52,ember-handbook")
        val actual = books.resolve("rules/ashfall-bestiary/plugin.yaml").readText()

        // Then
        assertEquals(expected, actual)
    }

    // An entry approved before approve kept its bases is merged against an older draft given by --base.
    @Test
    fun `an older draft given as the base lets the new draft in`() {
        // Given
        val books = booksBefore()
        val out = StringBuilder()
        val expected = Triple(
            "Approved: 1\ncheck-pack: 0 issues\n",
            approve.resolve("with-base/rules-soot-wraith.yaml").readText(),
            approve.resolve("with-base/approved-soot-wraith.yaml").readText(),
        )

        // When
        run(books, "--kind", "monsters", "--slugs", "soot-wraith", "--base", approve.resolve("older").path, out = out)
        val actual = Triple(
            out.toString(),
            books.resolve("rules/ashfall-bestiary/monsters/soot-wraith.yaml").readText(),
            books.resolve("import/ashfall-bestiary/.approved/monsters/soot-wraith.yaml").readText(),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an issue the plugins' check finds after approving is told and exits 1`() {
        // Given
        val books = booksBefore()
        val out = StringBuilder()
        val err = StringBuilder()
        val found = listOf("[ashfall-bestiary] rules/monsters/ash-crawler.yaml: hp: expected a number")
        val expected = Triple(1, "check-pack: 1 issues\n", "${found.single()}\n")

        // When
        val code = run(books, "--kind", "monsters", "--all", out = out, err = err, issues = found)
        val actual = Triple(code, out.lines().last { it.isNotEmpty() } + "\n", err.toString())

        // Then
        assertEquals(expected, actual)
    }
}
