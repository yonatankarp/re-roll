package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The draft command: a book's spells drafted with the encodings written ahead of time, beside the rules it requires.
class DraftCommandTest {
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/encodings")

    // A folder holding the rules plugin `fixture` (two classes and four reviewed spells) and an empty books folder.
    private fun aShelf(): File {
        val root = createTempDirectory("draft").toFile()
        fixtures.resolve("plugins").copyRecursively(root.resolve("plugins"))
        root.resolve("books").mkdirs()
        return root
    }

    // What a run told, and the files it left in the book's drafts folder, by name.
    private class Drafted(val code: Int, val out: String, val err: String, val files: Map<String, String>)

    private fun draft(shelf: File, vararg args: String, input: File = fixtures.resolve("ember-spells.txt")): Drafted {
        val out = StringBuilder()
        val err = StringBuilder()
        val books = shelf.resolve("books")
        val code = ImportCommandLine(out, err).run(
            listOf("draft", "--books", books.path, "--plugin", "ember-spells", "--kind", "spells", "--requires", "fixture", "--input", input.path) + args,
        )
        return Drafted(code, out.toString(), err.toString(), filesIn(books.resolve("import/ember-spells/spells")))
    }

    private fun filesIn(folder: File): Map<String, String> = folder.listFiles().orEmpty().sortedBy { it.name }.associate { it.name to it.readText() }

    private fun encodings() = arrayOf("--encodings", fixtures.resolve("ember-spells.encodings.json").path)

    // The report line the command ends with names the drafts folder under the books folder it was given.
    private fun told(file: String, shelf: File) = fixtures.resolve(file).readText().replace("Report: books/", "Report: ${shelf.resolve("books").path}/")

    @Test
    fun `each spell is drafted from its encoding a reviewed spell or its text alone with a report of what to look at`() {
        // Given
        val shelf = aShelf()
        val expected = Triple(0, told("drafted.out.txt", shelf), filesIn(fixtures.resolve("drafted")))

        // When
        val drafted = draft(shelf, *encodings())
        val actual = Triple(drafted.code, drafted.out, drafted.files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a draft made from the same text is passed over and one changed since or no draft at all is made again`() {
        // Given
        val shelf = aShelf()
        draft(shelf, *encodings())
        val drafts = shelf.resolve("books/import/ember-spells/spells")
        drafts.resolve("glow-bolt.yaml").apply { writeText(readText().replace("status: encoded", "status: bogus")) }
        drafts.resolve("swift-mend.yaml").apply { writeText(readText().replace(Regex("sourceHash: .*"), "sourceHash: 00000000")) }
        val expected = Triple(0, told("redrafted.out.txt", shelf), fixtures.resolve("redrafted.report.md").readText())

        // When
        val drafted = draft(shelf, *encodings())
        val actual = Triple(drafted.code, drafted.out, drafted.files.getValue("report.md"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with nothing to look at says so in its report`() {
        // Given
        val shelf = aShelf()
        val text = fixtures.resolve("ember-spells.txt").readText()
        val input = shelf.resolve("one.txt").apply { writeText(text.substring(text.indexOf("Swift Mend"), text.indexOf("Hissing Rebuke"))) }
        val expected = fixtures.resolve("clean.report.md").readText()

        // When
        val actual = draft(shelf, *encodings(), input = input).files.getValue("report.md")

        // Then
        assertEquals(expected, actual)
    }

    // A class only a second rules plugin the book requires holds, as an add-on class is, is named among a spell's classes.
    @Test
    fun `a spell's class only the second of the rules plugins a book requires holds is named from it`() {
        // Given
        val shelf = aShelf()
        val classes = shelf.resolve("plugins/rules/fixture/classes/core.yaml")
        val cleric = classes.readLines().single { "fixture:class/cleric" in it }
        classes.writeText(classes.readLines().filterNot { it == cleric }.joinToString("\n", postfix = "\n"))
        shelf.resolve("plugins/rules/tinker").apply { mkdirs() }.let { tinker ->
            tinker.resolve("plugin.yaml").writeText("id: tinker\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n")
            tinker.resolve("classes").apply { mkdirs() }.resolve("core.yaml").writeText(cleric.replace("fixture:class/cleric", "tinker:class/cleric") + "\n")
        }
        val expected = Triple(0, told("drafted.out.txt", shelf), filesIn(fixtures.resolve("drafted")).mapValues { (_, text) -> text.replace("fixture:class/cleric", "tinker:class/cleric") })

        // When
        val drafted = draft(shelf, *encodings(), "--requires", "fixture,tinker")
        val actual = Triple(drafted.code, drafted.out, drafted.files)

        // Then
        assertEquals(expected, actual)
    }

    // The book's own rules are read first, `--requires` naming them or not, so a class only they hold is named.
    @Test
    fun `a spell's class only the book's own rules hold is named from them whether requires names them or not`() {
        // Given
        val expected = listOf(0 to ownDrafted(), 0 to ownDrafted())

        // When
        val actual = listOf("fixture", "fixture,ember-spells").map { requires ->
            draft(ownClassShelf(), *encodings(), "--requires", requires).let { it.code to it.files }
        }

        // Then
        assertEquals(expected, actual)
    }

    // The Player's Handbook ranks above every other book, yet the book's own rules rank above it.
    @Test
    fun `a spell's class the book's own rules and the player's handbook both hold is named from the book's own`() {
        // Given
        val shelf = ownClassShelf()
        shelf.resolve("plugins/rules/phb").apply { mkdirs() }.let { phb ->
            phb.resolve("plugin.yaml").writeText("id: phb\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n")
            val cleric = shelf.resolve("books/rules/ember-spells/classes/core.yaml").readText()
            phb.resolve("classes").apply { mkdirs() }.resolve("core.yaml").writeText(cleric.replace("ember-spells:class/cleric", "phb:class/cleric"))
        }
        val expected = 0 to ownDrafted()

        // When
        val actual = draft(shelf, *encodings(), "--requires", "fixture,phb").let { it.code to it.files }

        // Then
        assertEquals(expected, actual)
    }

    // The fixture's cleric moved to the book's own rules, as an add-on book's own class is held.
    private fun ownClassShelf(): File {
        val shelf = aShelf()
        val classes = shelf.resolve("plugins/rules/fixture/classes/core.yaml")
        val cleric = classes.readLines().single { "fixture:class/cleric" in it }
        classes.writeText(classes.readLines().filterNot { it == cleric }.joinToString("\n", postfix = "\n"))
        shelf.resolve("books/rules/ember-spells").apply { mkdirs() }.let { own ->
            own.resolve("plugin.yaml").writeText("id: ember-spells\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: private\n")
            own.resolve("classes").apply { mkdirs() }.resolve("core.yaml").writeText(cleric.replace("fixture:class/cleric", "ember-spells:class/cleric") + "\n")
        }
        return shelf
    }

    private fun ownDrafted() = filesIn(fixtures.resolve("drafted")).mapValues { (_, text) -> text.replace("fixture:class/cleric", "ember-spells:class/cleric") }

    @Test
    fun `a spell d&d does not read is left out as invalid with what its reader found`() {
        // Given
        val shelf = aShelf()
        val input = shelf.resolve("blank.txt").apply {
            writeText("Blank Range\nLevel 1 Evocation (Wizard)\nCasting Time: Action\nRange:\nComponents: V\nDuration: Instantaneous\nA spell.\n")
        }
        val expected = listOf("Invalid: 1", "- **Blank Range:** invalid draft: range: ")

        // When
        val drafted = draft(shelf, *encodings(), input = input)
        val report = drafted.files.getValue("report.md").lines().first { it.startsWith("- **") }
        val actual = listOf(drafted.out.lines().first { it.startsWith("Invalid:") }, report.substringBefore("range: ") + "range: ")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `checking without encodings or drafting into a folder not cut from text is refused with exit 2`() {
        // Given
        val shelf = aShelf()
        val expected = listOf(
            2 to true,
            2 to "System dnd5.5e can't import \"monsters\" yet\n",
            2 to "System dnd5.5e can't import \"monsters\" yet\n",
        )

        // When
        val actual = listOf(
            draft(shelf, "--check").let { it.code to it.err.startsWith("Usage: import") },
            draft(shelf, "--kind", "monsters", *encodings()).let { it.code to it.err },
            draft(shelf, "--kind", "monsters").let { it.code to it.err },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slug given twice in the encodings is drafted from the one written last`() {
        // Given
        val shelf = aShelf()
        val text = fixtures.resolve("ember-spells.txt").readText()
        val input = shelf.resolve("one.txt").apply { writeText(text.substring(text.indexOf("Swift Mend"), text.indexOf("Hissing Rebuke"))) }
        val heal = """{"targeting": {"creatures": 1, "range": 60, "side": "ally"}, "resolution": {"kind": "automatic", "effects": """ +
            """[{"kind": "heal", "amount": {"dice": "1d4", "bonus": {"add": [{"kind": "spellMod"}]}}}]}}"""
        val twice = shelf.resolve("twice.json").apply { writeText("""{"swift-mend": {"encoding": null}, "swift-mend": {"encoding": $heal}}""") }
        val expected = 0 to "With mechanics: 1"

        // When
        val drafted = draft(shelf, "--encodings", twice.path, input = input)
        val actual = drafted.code to drafted.out.lines().first { it.startsWith("With mechanics:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rules a book requires that cannot be chosen are told and exit 1 drafting nothing`() {
        // Given
        val shelf = aShelf()
        shelf.resolve("plugins/rules/fixture/plugin.yaml").apply { writeText(readText().replace("distribution:", "requires:\n  - { plugin: absent, version: ^1 }\ndistribution:")) }
        val expected = Triple(1, "[fixture] missing plugin \"absent\"\n", emptyMap<String, String>())

        // When
        val actual = draft(shelf, *encodings()).let { Triple(it.code, it.err, it.files) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no plugin is told how it is used and encodings that cannot be read exit 1`() {
        // Given
        val shelf = aShelf()
        val missing = shelf.resolve("absent.json").path
        val expected = listOf(2, 1) to "Can't read $missing\n"

        // When
        val err = StringBuilder()
        val codes = listOf(
            ImportCommandLine(StringBuilder(), StringBuilder()).run(listOf("draft", "--kind", "spells", "--encodings", missing, "--input", "x")),
            ImportCommandLine(StringBuilder(), err).run(listOf("draft", "--plugin", "ember-spells", "--kind", "spells", "--encodings", missing, "--input", "x")),
        )
        val actual = codes to err.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `encodings that are not JSON or not a mapping by slug are refused with exit 1 naming the file`() {
        // Given
        val shelf = aShelf()
        val broken = shelf.resolve("broken.json").apply { writeText("""{"swift-mend": [1, }""") }
        val listed = shelf.resolve("listed.json").apply { writeText("""[{"encoding": null}]""") }
        val expected = listOf(1 to true, 1 to true) to "${listed.path} holds no encodings by slug"

        // When
        val runs = listOf(broken, listed).map { draft(shelf, "--encodings", it.path) }
        val actual = listOf(
            runs[0].code to (runs[0].err.startsWith("${broken.path}: ") && "line 1" in runs[0].err),
            runs[1].code to runs[1].files.isEmpty(),
        ) to runs[1].err.trim()

        // Then
        assertEquals(expected, actual)
    }
}
