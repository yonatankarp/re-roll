package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// Every book's library under the roots, each heading classified, and every link an entity or a coverage file writes
// that leads to nothing told.
class CoverageReportTest {
    @Test
    fun `each book's headings are counted and the missing ones by kind`() {
        // Given
        val storage = aStorage { twoBooks() }
        val expected = listOf(
            "Library coverage, 2 books, 5 headings: 4 linked, 1 structural, 0 missing",
            "  hb: 3 headings: 2 linked, 1 structural, 0 missing",
            "  ob: 2 headings: 2 linked (2 to a reprint), 0 structural, 0 missing",
            "Missing by kind: none",
        )

        // When
        val actual = storage.covered().lines()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every link to nothing and every value played with no entity is told`() {
        // Given
        val storage = aStorage { twoBooks() }
        val expected = listOf(
            "condition \"gone\", which the system plays, has no entity in any book",
            "links hb/0002-gloom#nothing, which no heading has",
            "links hb/0002-gloom#nothing to hb:spell/none, which no entity has",
            // Each plugin's files are read in the order of their paths.
            "hb:ruling/gloom-at-noon rules on hb:spell/none, which no entity has",
            "hb:spell/gloom names library heading hb/0009-gone, which no book has",
            "ob:feature/murk's reprint ob:spell/gloom is no feature of another edition",
            "ob:spell/bane's reprint ob:spell/gloom is no spell of another edition",
        )

        // When
        val actual = storage.covered().issues.map { it.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a glossary entry of the system is lore`() {
        // Given
        val storage = aStorage { twoBooks() }
        val expected = true

        // When
        val actual = storage.covered().entities.single { it.id == "hb:condition/dizzy" }.lore

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading neither linked nor structural fails`() {
        // Given
        val storage = aStorage { aBookWithItsWorld("[]\n") }
        val expected = listOf(true, "  hb: 2 headings: 0 linked, 1 structural, 1 missing (deity 1)")

        // When
        val actual = storage.covered().let { listOf(it.fails, it.lines()[1]) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin's lore counts as the book's that requires it`() {
        // Given
        val storage = aStorage { aBookWithItsWorld("- id: hb-world:deity/gloom\n  name: Gloom\n") }
        val expected = listOf(false, listOf(Triple("hb-world", "hb", NEW)))

        // When
        val actual = storage.covered().let { report -> listOf(report.fails, report.entities.map { Triple(it.plugin, it.book, it.edition) }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world entry seeing another that no entity is is told`() {
        // Given
        val storage = aStorage {
            aBookWithItsWorld(
                "- { id: hb-world:deity/gloom, name: Gloom, see: hb-world:deity/murk }\n" +
                    "- { id: hb-world:deity/murk, name: Murk, see: hb-world:deity/gone }\n",
            )
        }
        val expected = listOf("hb-world:deity/murk sees hb-world:deity/gone, which no entity has")

        // When
        val actual = storage.covered().issues.map { it.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `there are no books where there is no library`() {
        // Given
        val storage = aStorage { emptyFolder("books") }
        val expected = emptyList<CoverageReport.Book>()

        // When
        val actual = storage.covered().books

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a family's members that no entity is are told, the family among them`() {
        // Given
        val storage = aStorage {
            file("books/rules/hb/plugin.yaml", HANDBOOK_MANIFEST)
            file("books/library/hb/0001-intro.md", "# Chapter 1: Intro\n")
            file("books/coverage/hb.yaml", "members:\n  hb:monster-family/shades: [hb:monster/shade]\n")
        }
        val expected = listOf(
            "members of hb:monster-family/shades name hb:monster-family/shades, which no entity has",
            "members of hb:monster-family/shades name hb:monster/shade, which no entity has",
        )

        // When
        val actual = storage.covered().issues.map { it.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure's own entry that names no heading is no entity`() {
        // Given
        val storage = aStorage { twoBooks() }
        val expected = listOf("adv:monster/shade")

        // When
        val actual = storage.covered().entities.filter { it.plugin == "adv" }.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a coverage file's edition is the book's where no plugin gives one`() {
        // Given
        val storage = aStorage {
            file("books/library/lib/0001-intro.md", "# Chapter 1: Intro\n")
            file("books/coverage/lib.yaml", "edition: old\n")
        }
        val expected = listOf(OLD)

        // When
        val actual = storage.covered().books.map { it.edition }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin's lore is the first book's, by id, of those that require it`() {
        // Given
        val storage = aStorage {
            for (book in listOf("zz", "aa")) file("books/rules/$book/plugin.yaml", HANDBOOK_MANIFEST.replace("id: hb", "id: $book") + "requires:\n  - { plugin: lore, version: ^1 }\n")
            file("books/worlds/lore/plugin.yaml", "id: lore\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n")
            file("books/worlds/lore/deities/all.yaml", "- { id: lore:deity/gloom, name: Gloom }\n")
        }
        val expected = listOf("aa")

        // When
        val actual = storage.covered().entities.map { it.book }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading linked to several entities is counted once, and an id among them that no entity has is told`() {
        // Given
        val storage = aStorage {
            aBookSavedAgain(RECORD)
            file("books/rules/hb/spells/murk.yaml", "- id: hb:spell/murk\n  name: Murk\n  library: [hb/0002-gloom]\n")
            file("books/rules/ob/plugin.yaml", "id: ob\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: sys@^1\nedition: old\ndistribution: private\n")
            file("books/rules/ob/spells/dusk.yaml", "- id: ob:spell/dusk\n  name: Dusk\n")
            file("books/coverage/hb.yaml", "rules:\n  - { is: structural }\nlinks:\n  hb/0001-gloom#night-words: [hb:spell/bane, hb:spell/none, ob:spell/dusk]\n")
        }
        val expected = Triple(
            "  hb: 3 headings: 2 linked (1 to a reprint), 1 structural, 0 missing",
            listOf("links hb/0002-gloom#night-words to hb:spell/none, which no entity has"),
            listOf(listOf("hb:spell/murk", "hb:spell/gloom"), listOf("hb:spell/bane", "ob:spell/dusk")),
        )

        // When
        val covered = storage.covered()
        val linked = covered.books.single().verdicts.filterIsInstance<Verdict.Linked>().map { verdict -> verdict.entities.map { it.id } }
        val actual = Triple(covered.lines()[1], covered.issues.map { it.message }, linked)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id an earlier save had links through the book's record of section ids`() {
        // Given
        val storage = aStorage { aBookSavedAgain(RECORD) }
        val expected = emptyList<String>() to listOf("hb:spell/gloom", "hb:spell/bane")

        // When
        val covered = storage.covered()
        val actual = covered.issues.map { it.message } to covered.books.single().verdicts.filterIsInstance<Verdict.Linked>().map { it.entity.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading the record lacks, an id moved with no alias and an alias to nothing are told`() {
        // Given
        val record = """{"ids": ["0002-gloom", "0002-gloom#night-words", "0002-gloom#murk"], "aliases": {"0001-gloom": "0002-gloom", "0001-gone": "0009-gone"}}"""
        val storage = aStorage { aBookSavedAgain(record) }
        val expected = listOf(
            "heading hb/0003-dusk is not in the record of section ids",
            "section hb/0002-gloom#murk moved with no alias",
            "alias hb/0001-gone leads to hb/0009-gone, which no heading has",
        )

        // When
        val actual = storage.covered().issues.map { it.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record that cannot be read is told, and leads no id an earlier save had anywhere`() {
        // Given
        val storage = aStorage { aBookSavedAgain("{ not json") }
        val expected = listOf(
            "ids.json is no record of section ids",
            "links hb/0001-gloom#night-words, which no heading has",
            "hb:spell/gloom names library heading hb/0001-gloom, which no book has",
        )

        // When
        val actual = storage.covered().issues.map { it.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure's scenes, encounters and NPCs link the headings they name, and each that no book has is told`() {
        // Given
        val storage = aStorage {
            aBookSavedAgain(RECORD)
            file("books/adventures/adv/plugin.yaml", "id: adv\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: sys@^1\ndistribution: private\n")
            file("books/adventures/adv/scenes.yaml", "- { id: gate, text: T, library: [hb/0003-dusk, hb/0009-gone] }\n- { id: hall, text: T }\n")
            file("books/library/hb/0004-hall.md", "## Hall\n### Door\n")
            file("books/adventures/adv/encounters.yaml", "- { id: ambush, library: [hb/0004-hall#door] }\n")
            // Night Words moved with its file, whose alias leads to it; Gone was never a heading.
            file("books/adventures/adv/npcs.yaml", "- { id: sage, name: S, library: [hb/0001-gloom#night-words, hb/0001-gloom#gone] }\n")
        }
        val expected = listOf(
            "adv:npc/sage names library heading hb/0001-gloom#gone, which no book has",
            "adv:scene/gate names library heading hb/0009-gone, which no book has",
        ) to mapOf("hb/0002-gloom#night-words" to "adv:npc/sage", "hb/0003-dusk" to "adv:scene/gate", "hb/0004-hall#door" to "adv:encounter/ambush")

        // When
        val covered = storage.covered()
        val linked = covered.books.single().verdicts.filterIsInstance<Verdict.Linked>().filter { it.entity.id.startsWith("adv:") }
        val actual = covered.issues.map { it.message }.filter { it.startsWith("adv:") } to linked.associate { it.heading.id to it.entity.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link naming a heading's read-aloud boxes or its notes links that heading, through its alias too, and is not told`() {
        // Given
        val storage = aStorage {
            aBookSavedAgain(RECORD)
            file("books/adventures/adv/plugin.yaml", "id: adv\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: sys@^1\ndistribution: private\n")
            file("books/adventures/adv/scenes.yaml", "- { id: gate, text: T, library: ['hb/0003-dusk#notes'] }\n")
            file("books/adventures/adv/npcs.yaml", "- { id: sage, name: S, library: ['hb/0001-gloom#night-words#box=1-2'] }\n")
        }
        val expected = emptyList<String>() to mapOf("hb/0002-gloom#night-words" to "adv:npc/sage", "hb/0003-dusk" to "adv:scene/gate")

        // When
        val covered = storage.covered()
        val linked = covered.books.single().verdicts.filterIsInstance<Verdict.Linked>().filter { it.entity.id.startsWith("adv:") }
        val actual = covered.issues.map { it.message }.filter { it.startsWith("adv:") } to linked.associate { it.heading.id to it.entity.id }

        // Then
        assertEquals(expected, actual)
    }

    // A handbook whose Gloom section moved from file 0001 to 0002, its spell and coverage still naming the old ids, and
    // the [record] of its section ids.
    private fun Storage.aBookSavedAgain(record: String) {
        file("books/rules/hb/plugin.yaml", HANDBOOK_MANIFEST)
        file("books/rules/hb/spells/gloom.yaml", "- id: hb:spell/gloom\n  name: Gloom\n  library: [hb/0001-gloom]\n- id: hb:spell/bane\n  name: Bane\n")
        file("books/library/hb/0002-gloom.md", "## Shadow Rites\n### Night Words\n")
        file("books/library/hb/0003-dusk.md", "## Dusk\n")
        file("books/library/hb/ids.json", record)
        file("books/coverage/hb.yaml", "rules:\n  - { is: structural }\nlinks:\n  hb/0001-gloom#night-words: [hb:spell/bane]\n")
    }

    // A handbook (hb) of the new edition with a spell, a ruling and a glossary condition, an older book (ob) reprinting
    // it, and an adventure whose own stat block names one of the handbook's headings.
    private fun Storage.twoBooks() {
        file("books/rules/hb/plugin.yaml", HANDBOOK_MANIFEST)
        file("books/rules/hb/spells/gloom.yaml", "- id: hb:spell/gloom\n  name: Gloom\n  library: [hb/0002-gloom, hb/0009-gone]\n")
        file("books/rules/hb/rulings/gloom-at-noon.yaml", "- id: hb:ruling/gloom-at-noon\n  name: Gloom at noon?\n  about: [hb:spell/gloom, hb:spell/none]\n")
        file("books/rules/ob/plugin.yaml", "id: ob\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: sys@^1\nedition: old\ndistribution: private\n")
        file("books/rules/ob/spells/gloom.yaml", "- id: ob:spell/gloom\n  name: Gloom\n  reprint: hb:spell/gloom\n- id: ob:spell/bane\n  name: Bane\n  reprint: ob:spell/gloom\n")
        // Reprinted as another kind, by its whole id: no issue. Another kind in its own edition still is one.
        file("books/rules/ob/features/smite.yaml", "- id: ob:feature/smite\n  name: Smite\n  reprint: hb:spell/gloom\n- id: ob:feature/murk\n  name: Murk\n  reprint: ob:spell/gloom\n")
        file("books/rules/hb/conditions/dizzy.yaml", "- id: hb:condition/dizzy\n  name: Dizzy\n")
        file("books/library/hb/0001-intro.md", "# Chapter 1: Intro\n")
        file("books/library/hb/0002-gloom.md", "## Shadows\n### Bane\n")
        // An adventure's own stat blocks link only by their library: Bane names no heading, so it is not matched.
        file("books/adventures/adv/plugin.yaml", "id: adv\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: sys@^1\ndistribution: private\n")
        file("books/adventures/adv/monsters/local.yaml", "- id: adv:monster/bane\n  name: Bane\n- id: adv:monster/shade\n  name: Shade\n  library: [hb/0002-gloom#bane]\n")
        file("books/library/ob/0001-gloom.md", "# Gloom\n## Bane\n")
        file("books/coverage/hb.yaml", "rules:\n  - { levels: [3], is: deity }\nlinks:\n  hb/0002-gloom#nothing: [hb:spell/none]\n")
    }

    // The handbook requiring its world plugin, whose deities are [deities], and a library of a chapter and one god.
    private fun Storage.aBookWithItsWorld(deities: String) {
        file("books/rules/hb/plugin.yaml", "${HANDBOOK_MANIFEST}requires:\n  - { plugin: hb-world, version: ^1 }\n")
        file("books/worlds/hb-world/plugin.yaml", "id: hb-world\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n")
        file("books/worlds/hb-world/deities/all.yaml", deities)
        file("books/library/hb/0001-gods.md", "# Chapter 1: Gods\n## Gloom\n")
        file("books/coverage/hb.yaml", "rules:\n  - { levels: [2], is: deity }\n")
    }

    // The coverage of the books in this storage, played by a system whose glossary condition Dizzy it plays, and Gone.
    private fun Storage.covered(): CoverageReport = checkCoverage(Folders(folder), listOf("books"), SYSTEM)

    private companion object {
        const val RECORD = """{"ids": ["0002-gloom", "0002-gloom#night-words", "0003-dusk"], "aliases": {"0001-gloom": "0002-gloom"}}"""
        const val HANDBOOK_MANIFEST = "id: hb\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: sys@^1\ndistribution: private\n"
        val SYSTEM = CoverageSystem("sys", { it ?: NEW }, setOf("condition"), listOf("condition" to listOf("dizzy", "gone")))
    }
}
