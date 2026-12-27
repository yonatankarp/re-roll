package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The world step over a made-up shelf: lore, rulings, families, lairs, text kinds and skills drafted, with their
// indexes, each compared with what the old command wrote over the same shelf.
class WorldCommandTest {
    private val repository = File(System.getProperty("reroll.repository"))
    private val fixture = repository.resolve("testing/importer/world/command")

    // A books folder not made yet, beside the shipped rules' manifest alone, so none of their entries is on the shelf.
    private fun besideTheShippedRules(): File {
        val base = createTempDirectory("shelf").toFile()
        val manifest = "plugins/rules/srd52/plugin.yaml"
        repository.resolve(manifest).copyTo(base.resolve(manifest))
        return base.resolve("books")
    }

    // The made-up shelf copied as a books folder.
    private fun shelfBefore(): File = besideTheShippedRules().also { fixture.resolve("before/content").copyRecursively(it) }

    // What the step tells, its exit code, the summary and the warnings.
    private data class Told(val code: Int, val out: String, val err: String)

    private fun worldStep(shelf: File): Told {
        val out = StringBuilder()
        val err = StringBuilder()
        val code = ImportCommandLine(out, err).run(listOf("world", "--books", shelf.path))
        return Told(code, out.toString(), err.toString())
    }

    private fun toldAs(prefix: String) = Told(0, fixture.resolve("${prefix}out.txt").readText(), fixture.resolve("${prefix}err.txt").readText())

    // Every file under a folder whose path inside it [picked] picks, by that path, with its text.
    private fun filesOf(folder: File, picked: (String) -> Boolean = { true }): Map<String, String> =
        folder.walk().filter { it.isFile }.map { it.relativeTo(folder).invariantSeparatorsPath to it }
            .filter { (path, _) -> picked(path) }.associate { (path, file) -> path to file.readText() }

    // The files the old command left over the shelf, run twice, that [picked] picks: one run of the step leaves them,
    // where the old command's first run left dusk's links.json out (`after`) until the entries it wrote were read.
    private fun leftByTheOldStep(picked: (String) -> Boolean) = filesOf(fixture.resolve("second/content"), picked)

    // The files the step leaves over a copy of the shelf that [picked] picks.
    private fun leftByTheStep(picked: (String) -> Boolean): Map<String, String> {
        val shelf = shelfBefore()
        val _ = worldStep(shelf)
        return filesOf(shelf, picked)
    }

    @Test
    fun `the step refuses a books folder with no shipped rules beside it and writes nothing`() {
        // Given
        val shelf = shelfBefore()
        val manifest = shelf.resolveSibling("plugins/rules/srd52/plugin.yaml")
        shelf.resolveSibling("plugins").deleteRecursively()
        val told = "Can't find the shipped rules at $manifest: the world step needs the plugins folder beside the books folder\n"
        val expected = Told(1, "", told) to filesOf(fixture.resolve("before/content"))

        // When
        val actual = worldStep(shelf) to filesOf(shelf)

        // Then
        assertEquals(expected, actual)
    }

    // Lore into a world plugin that exists and into ones made, each book's manifest edited in place to require its
    // new one: a block list, comments and quoting kept, and a flow list, empty or not.
    @Test
    fun `lore goes into the world plugins and each book's manifest comes to require its own`() {
        // Given
        val picked = { path: String -> path.startsWith("worlds/") || path.endsWith("/plugin.yaml") }
        val expected = leftByTheOldStep(picked)

        // When
        val actual = leftByTheStep(picked)

        // Then
        assertEquals(expected, actual)
    }

    // A question's ruling named from it, cut at a word near 60 letters; an erratum's of a book by its title or by
    // another name, an unheld book's of none; and the ruling book's index.
    @Test
    fun `rulings are written with what they rule on and the ruling book's index`() {
        // Given
        val picked = { path: String -> "/rulings/" in path || path.endsWith("/rulings.json") }
        val expected = leftByTheOldStep(picked)

        // When
        val actual = leftByTheStep(picked)

        // Then
        assertEquals(expected, actual)
    }

    // A family's members by its stat blocks, its list or the coverage file, a required book's only; a family another
    // book owns skipped and listed as that family; lairs' owners by name or under a family, those printing in-lair
    // numbers.
    @Test
    fun `families and lairs are written with their members and owners`() {
        // Given
        val picked = { path: String -> "/monster-families/" in path || "/lairs/" in path }
        val expected = leftByTheOldStep(picked)

        // When
        val actual = leftByTheStep(picked)

        // Then
        assertEquals(expected, actual)
    }

    // A link to another book's section names the first of that entity's own headings.
    @Test
    fun `each book's links to other books' sections are indexed`() {
        // Given
        val picked = { path: String -> path.endsWith("/links.json") }
        val expected = leftByTheOldStep(picked)

        // When
        val actual = leftByTheStep(picked)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each book's sections are indexed by their kind`() {
        // Given
        val picked = { path: String -> path.endsWith("/kinds.json") }
        val expected = leftByTheOldStep(picked)

        // When
        val actual = leftByTheStep(picked)

        // Then
        assertEquals(expected, actual)
    }

    // The shelf with the coverage file of [book] also linking the headings [links] writes.
    private fun shelfLinking(links: String, book: String = "ashen"): File =
        shelfBefore().also { it.resolve("coverage/$book.yaml").appendText("links:\n  $links\n") }

    // The codex is told as the spell, and states a fog and a family that have their own sections later: it is shown as
    // the fog's kind too, and dusk's link still leads to the family's own section.
    @Test
    fun `a section is shown as each kind it states, and a link leads to an entry's own section before it`() {
        // Given
        val shelf = shelfLinking(
            "ashen/0001-ashen-codex: [ashen:spell/frostbolt, ashen:environmental-effect/bitter-fog, ashen:monster-family/ash-wolves]",
        )
        val fog = """      {
        "heading": "Ashen Codex",
        "kind": "environmental-effect"
      }"""
        val expected = fixture.resolve("second/content").let { left ->
            val kinds = left.resolve("library/ashen/kinds.json").readText()
            kinds.replaceFirst("  \"kinds\": {\n", "  \"kinds\": {\n    \"0001-ashen-codex.md\": [\n$fog\n    ],\n") to
                left.resolve("library/dusk/links.json").readText()
        }

        // When
        val _ = worldStep(shelf)
        val actual = shelf.resolve("library/ashen/kinds.json").readText() to shelf.resolve("library/dusk/links.json").readText()

        // Then
        assertEquals(expected, actual)
    }

    // The heading below the Ash Wolves is told as another book's family, so ashen drafts its own, and the hound stated
    // beside it is still one of the Ash Wolves.
    @Test
    fun `an entry drafted for a heading leaves the entries linked beside it`() {
        // Given
        val shelf = shelfLinking("ashen/0004-bestiary#ash-wolves-lair: [brine:monster-family/tide-things, ashen:monster/gloom-hound]")
        val expected = fixture.resolve("second/content/rules/ashen/monster-families/ash-wolves.yaml").readText().trimEnd() +
            "\n    - ashen:monster-family/ash-wolves-lair\n    - ashen:monster/gloom-hound\n"

        // When
        val _ = worldStep(shelf)
        val actual = shelf.resolve("rules/ashen/monster-families/ash-wolves.yaml").readText()

        // Then
        assertEquals(expected, actual)
    }

    // The atlas is told as a spell and states ashen's wolf pup beside it, whose family is the Ash Wolves.
    @Test
    fun `a stat block of another book a heading states beside another entry links its family`() {
        // Given
        val shelf = shelfLinking("brine/0001-brine-atlas: [ashen:spell/frostbolt, ashen:monster/ash-wolf-pup]", "brine")
        val family = """    "0001-brine-atlas.md": [
      {
        "book": "ashen",
        "file": "0004-bestiary.md",
        "heading": "Ash Wolves",
        "rel": "family"
      }
    ]"""
        val expected = fixture.resolve("second/content/library/brine/links.json").readText().replace("\n    ]\n  }", "\n    ],\n$family\n  }")

        // When
        val _ = worldStep(shelf)
        val actual = shelf.resolve("library/brine/links.json").readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area under a heading that states another edition's place stays homeless`() {
        // Given
        val shelf = shelfLinking("ashen/0005-roads: [ashen:spell/frostbolt, basic-rules-2014:place/old-keep]")
        val expected = toldAs("")

        // When
        val actual = worldStep(shelf)

        // Then
        assertEquals(expected, actual)
    }

    // The later of two tables of the same size, never a smaller one after; a skill written before kept; a long text
    // left unfolded.
    @Test
    fun `the skills of the fullest table are written`() {
        // Given
        val picked = { path: String -> "/skills/" in path }
        val expected = leftByTheOldStep(picked)

        // When
        val actual = leftByTheStep(picked)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's other text kinds are drafted into its rules`() {
        // Given
        val picked = { path: String -> "/conditions/" in path || "/environmental-effects/" in path }
        val expected = leftByTheOldStep(picked)

        // When
        val actual = leftByTheStep(picked)

        // Then
        assertEquals(expected, actual)
    }

    // A heading linked to another edition's entity is a reprint and drafts nothing; a book whose manifest the game
    // refuses (an unknown key, or no distribution) is no rules plugin and gets nothing.
    @Test
    fun `the step writes nothing else`() {
        // Given
        val picked = { _: String -> true }
        val expected = leftByTheOldStep(picked)

        // When
        val actual = leftByTheStep(picked)

        // Then
        assertEquals(expected, actual)
    }

    // A keyed area with no place, a family with no stat blocks, and each book with no rules plugin, a refused manifest's
    // among them; and the summary of what was written.
    @Test
    fun `the step tells what it wrote and what it could not`() {
        // Given
        val shelf = shelfBefore()
        val expected = toldAs("")

        // When
        val actual = worldStep(shelf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `run again over what it wrote the step writes nothing new and says so`() {
        // Given
        val shelf = shelfBefore()
        val _ = worldStep(shelf)
        val expected = toldAs("second-") to filesOf(fixture.resolve("second/content"))

        // When
        val told = worldStep(shelf)
        val actual = told to filesOf(shelf)

        // Then
        assertEquals(expected, actual)
    }

    // One run leaves what a second run over it leaves, the shelf's files laid down in either order.
    @Test
    fun `one run leaves byte for byte what running it again leaves whatever order the shelf was copied in`() {
        // Given
        val once = besideTheShippedRules()
        val source = fixture.resolve("before/content")
        source.walk().filter { it.isFile }.sortedByDescending { it.path }.forEach { it.copyTo(once.resolve(it.relativeTo(source))) }
        val twice = shelfBefore()
        val _ = worldStep(twice)

        // When
        val _ = worldStep(once)
        val _ = worldStep(twice)

        // Then
        assertEquals(filesOf(twice), filesOf(once))
    }

    // A deliberate difference: the old step failed on a rules manifest that requires nothing; it gains the list at
    // its end, every other line as written.
    @Test
    fun `a book's manifest that requires nothing comes to require its new world plugin`() {
        // Given
        val shelf = shelfBefore()
        val manifest = shelf.resolve("rules/dusk/plugin.yaml")
        manifest.writeText("# Tales.\nid: dusk\nkind: rules\nversion: '1.0.0'\nsdk: \"^1\"\nsystem: dnd5.5e@^1\n\ndistribution: shipped\n")
        val expected = "# Tales.\nid: dusk\nkind: rules\nversion: '1.0.0'\nsdk: \"^1\"\nsystem: dnd5.5e@^1\n\ndistribution: shipped\nrequires:\n  - plugin: dusk-world\n    version: ^1\n"

        // When
        val _ = worldStep(shelf)
        val actual = manifest.readText()

        // Then
        assertEquals(expected, actual)
    }
}
