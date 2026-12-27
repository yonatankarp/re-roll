package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's manifest: each heading, row, run-in label and stat block of its saved page is an entity of the book,
// structural, or not played on purpose, as the first of its rules that applies says.
class ManifestTest {
    private val entities = listOf(
        anEntity("hb:class/drummer", "Drummer"),
        anEntity("hb:feature/drummer-steady-beat", "Steady Beat"),
        anEntity("hb:feature/drummer-loud-finish", "Loud Finish"),
        anEntity("hb:feature/drummer-loud-finish-9", "Loud Finish"),
        anEntity("hb:item/glow-jar", "Glow Jar"),
        anEntity("hb:table/omens", "Omens"),
        anEntity("ob:item/mud-boots", "Mud Boots"),
    )
    private val index = EntityIndex(entities)
    private val items = listOf(
        anItem("drummer", What.Heading, listOf("Classes"), "Drummer", level = 2),
        anItem("beat", What.Heading, listOf("Classes", "Drummer"), "Level 1: Steady Beat"),
        anItem("finish", What.Heading, listOf("Classes", "Drummer"), "Level 5: Loud Finish"),
        anItem("finish-2", What.Heading, listOf("Classes", "Drummer"), "Level 9: Loud Finish"),
        anItem("echo", What.Heading, listOf("Classes", "Drummer"), "Level 3: Echo"),
        anItem("jar", What.Row, listOf("Gear"), "Glow Jar", table = "Gear"),
        anItem("boots", What.Row, listOf("Gear"), "Mud Boots", table = "Gear"),
        anItem("omen-1", What.Row, listOf("Lore"), "1", table = "Omens"),
        anItem("planes", What.Row, listOf("Lore"), "Cloud Sea", table = "Planes"),
        anItem("intro", What.Heading, listOf("Welcome"), "Read This First"),
        anItem("stray", What.RunIn, listOf("Gear"), "Footnote"),
    )
    private val rules = """
        rules:
          - { what: [heading], path: "^Classes${'$'}", is: class }
          - { what: [heading], path: "^Classes > (\\w+)${'$'}", is: feature, id: "{path1}-{name}" }
          - { what: [row], table: "^Gear${'$'}", is: item }
          - { what: [row], table: "^Omens${'$'}", is: table, id: "{table}" }
          - { what: [row], table: "^Planes${'$'}", is: not-played, reason: lore only }
          - { path: ^Welcome, is: structural }
        links:
          glow-jar-again: [hb:item/glow-jar]
    """.trimIndent()

    @Test
    fun `each item is read by the first rule that fits it`() {
        // Given
        val expected = listOf(
            "drummer: linked hb:class/drummer",
            "beat: linked hb:feature/drummer-steady-beat",
            "finish: linked hb:feature/drummer-loud-finish",
            "finish-2: linked hb:feature/drummer-loud-finish-9",
            "echo: missing feature",
            "jar: linked hb:item/glow-jar",
            // Another book's entity of the same name says nothing of this one.
            "boots: missing item",
            "omen-1: linked hb:table/omens",
            "planes: not played",
            "intro: structural",
            "stray: unmapped",
        )

        // When
        val actual = statuses(items, rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another book's entity counts where the rule names that book or writes its whole id`() {
        // Given
        val boots = listOf(anItem("boots", What.Row, listOf("Gear"), "Mud Boots", table = "Gear"), anItem("boots-2", What.Row, listOf("Gear"), "Mud Boots", table = "Kit"))
        val written = "rules:\n  - { table: ^Gear${'$'}, is: item, from: [ob] }\n  - { table: ^Kit${'$'}, is: item, id: \"ob:item/{name}\" }\n"
        val expected = listOf("boots: linked ob:item/mud-boots", "boots-2: linked ob:item/mud-boots")

        // When
        val actual = statuses(boots, written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an explicit link is followed before any rule`() {
        // Given
        val expected = listOf("stray: linked hb:item/glow-jar")

        // When
        val actual = statuses(listOf(anItem("stray", What.RunIn, listOf("Gear"), "Footnote")), "links:\n  stray: [hb:item/glow-jar]\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name with a level label names the id ending in its level first`() {
        // Given
        val expected = listOf(listOf("bell-ringer-big-swing-9", "bell-ringer-big-swing"), listOf("mage-s-odds"))

        // When
        val actual = listOf(
            templateIds("{path1}-{name}", anItem("x", What.Heading, listOf("A", "Bell Ringer"), "Level 9: Big Swing (Once)")),
            templateIds("{table}", anItem("x", What.Row, emptyList(), "1", table = "Mage’s Odds")),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a not-played rule says why`() {
        // Given
        val expected = listOf(listOf("rules.0: a not-played rule says why"), emptyList())

        // When
        val actual = listOf("{ is: not-played }", "{ is: not-played, reason: lore }").map { rule ->
            when (val read = ManifestRules.of(yamlOf("rules:\n  - $rule\n"))) {
                is Decoded.Read -> emptyList()
                is Decoded.Refused -> read.flaws.map { it.message }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link to nothing is told and fails and an adventure's people are linked`() {
        // Given
        val storage = aStorage {
            file("books/coverage/hb.manifest.yaml", "source: abc\nitems:\n$ITEMS_WRITTEN  - { id: fence, what: runin, path: [Gear], name: Fenn the Fence }\n")
            file(
                "books/coverage/hb.yaml",
                "manifest:\n  links:\n    jar: [hb:item/glow-jar]\n    nowhere: [hb:item/glow-jar]\n    beat: [hb:feature/nothing]\n  rules:\n" +
                    "    - { what: [runin], name: Fenn, is: npc, from: [caper] }\n    - { is: structural }\n",
            )
            file("books/adventures/caper/plugin.yaml", "id: caper\nrequires:\n  - { plugin: hb, version: ^1 }\n")
            file("books/adventures/caper/npcs.yaml", "- id: fenn\n  name: Fenn the Fence\n")
        }
        val expected = listOf(
            listOf("manifest links nowhere, which no item has", "manifest links beat to hb:feature/nothing, which no entity has"),
            true,
            "Manifest hb: 12 items: 2 linked, 10 structural, 0 not played, 0 missing, 0 unmapped",
        )

        // When
        val actual = checkManifests(Folders(storage.folder), listOf("books"), coverageOfTheHandbook())
            .let { listOf(it.issues.map { issue -> issue.message }, it.fails, it.lines().first()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest every item of which a rule reads passes`() {
        // Given
        val storage = aStorage {
            file("books/coverage/hb.manifest.yaml", "source: abc\nitems:\n$ITEMS_WRITTEN")
            file("books/coverage/hb.yaml", "manifest:\n  rules:\n    - { is: structural }\n")
        }
        val expected = false

        // When
        val actual = checkManifests(Folders(storage.folder), listOf("books"), coverageOfTheHandbook()).fails

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule's levels hold only the headings at those levels`() {
        // Given
        val headings = listOf(
            anItem("two", What.Heading, listOf("Lore"), "Far Away", level = 2),
            anItem("three", What.Heading, listOf("Lore"), "Far Away", level = 3),
            anItem("none", What.RunIn, listOf("Lore"), "Far Away"),
        )
        val expected = listOf("two: structural", "three: missing class", "none: missing class")

        // When
        val actual = statuses(headings, "rules:\n  - { level: [2], is: structural }\n  - { is: class }\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule's from counts an entity of the plugin it names, a world plugin's of another book`() {
        // Given
        val cloak = EntityIndex(listOf(anEntity("ob-world:item/mud-cloak", "Mud Cloak").copy(book = "ob")))
        val read = rulesOf("rules:\n  - { is: item, from: [ob-world] }\n")
        val expected = listOf("ob-world:item/mud-cloak")

        // When
        val actual = classifyItems("hb", NEW, listOf(anItem("cloak", What.Row, listOf("Gear"), "Mud Cloak", table = "Gear")), read, cloak)
            .filterIsInstance<ItemVerdict.Linked>().map { it.entity.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row is told with its table, and without one where its table is written empty`() {
        // Given
        val rows = listOf(anItem("r1", What.Row, listOf("A", "B"), "Foo", table = "Gear"), anItem("r2", What.Row, listOf("A", "B"), "Foo", table = ""))
        val expected = listOf("  missing feat: Foo (row r1, in A > B [Gear])", "  missing feat: Foo (row r2, in A > B)")

        // When
        val actual = ManifestReport(listOf("hb" to rows.map { ItemVerdict.Missing(it, "feat") }), emptyList()).lines().drop(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a template's heading index past any number names no heading`() {
        // Given
        val expected = listOf("-big-swing")

        // When
        val actual = templateIds("{path99999999999}-{name}", anItem("x", What.Heading, listOf("A"), "Big Swing"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a coverage file that cannot be read is told by the manifest check and its book left out`() {
        // Given
        val storage = aStorage {
            file("books/coverage/hb.manifest.yaml", "source: abc\nitems:\n$ITEMS_WRITTEN")
            file("books/coverage/hb.yaml", "rules: 3\n")
        }
        val expected = listOf(listOf("books/coverage/hb.yaml"), emptyList<String>())

        // When
        val actual = checkManifests(Folders(storage.folder), listOf("books"), coverageOfTheHandbook())
            .let { report -> listOf(report.issues.map { it.file }, report.books.map { it.first }) }

        // Then
        assertEquals(expected, actual)
    }

    // An item of the handbook's saved page.
    private fun anItem(id: String, what: What, path: List<String>, name: String, level: Int? = null, table: String? = null) =
        ManifestItem(id, what, path, name, level, table)

    // What each of [items] is, as "<id>: <status> <entity or kind>", by the manifest rules [written].
    private fun statuses(items: List<ManifestItem>, written: String): List<String> {
        val read = rulesOf(written)
        return classifyItems("hb", NEW, items, read, index).map { verdict ->
            val id = verdict.item.id
            when (verdict) {
                is ItemVerdict.Linked -> "$id: linked ${verdict.entity.id}"
                is ItemVerdict.Structural -> "$id: structural"
                is ItemVerdict.NotPlayed -> "$id: not played"
                is ItemVerdict.Missing -> "$id: missing ${verdict.kind}"
                is ItemVerdict.Unmapped -> "$id: unmapped"
            }
        }
    }

    // The manifest rules [written].
    private fun rulesOf(written: String): ManifestRules = when (val decoded = ManifestRules.of(yamlOf(written))) {
        is Decoded.Read -> decoded.value
        is Decoded.Refused -> error(decoded.flaws.joinToString { it.message })
    }

    // What coverage found of the handbook: its edition and these entities.
    private fun coverageOfTheHandbook() = CoverageReport(listOf(CoverageReport.Book("hb", NEW, emptyList())), entities, emptyList())

    private companion object {
        // The handbook's eleven items, as its manifest file lists them.
        val ITEMS_WRITTEN = """
            |  - { id: drummer, what: heading, path: [Classes], name: Drummer, level: 2 }
            |  - { id: beat, what: heading, path: [Classes, Drummer], name: "Level 1: Steady Beat" }
            |  - { id: finish, what: heading, path: [Classes, Drummer], name: "Level 5: Loud Finish" }
            |  - { id: finish-2, what: heading, path: [Classes, Drummer], name: "Level 9: Loud Finish" }
            |  - { id: echo, what: heading, path: [Classes, Drummer], name: "Level 3: Echo" }
            |  - { id: jar, what: row, path: [Gear], name: Glow Jar, table: Gear }
            |  - { id: boots, what: row, path: [Gear], name: Mud Boots, table: Gear }
            |  - { id: omen-1, what: row, path: [Lore], name: "1", table: Omens }
            |  - { id: planes, what: row, path: [Lore], name: Cloud Sea, table: Planes }
            |  - { id: intro, what: heading, path: [Welcome], name: Read This First }
            |  - { id: stray, what: runin, path: [Gear], name: Footnote }
            |
        """.trimMargin()
    }
}
