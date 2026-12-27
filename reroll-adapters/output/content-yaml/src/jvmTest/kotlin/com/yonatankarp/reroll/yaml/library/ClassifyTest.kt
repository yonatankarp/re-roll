package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's rules decide what each heading is: the first rule that applies, each matching within its kinds.
class ClassifyTest {
    private val index = EntityIndex(HANDBOOK)

    @Test
    fun `the first rule that fits a heading's section level and wording decides`() {
        // Given
        val rules = """
            rules:
              - { sections: 0010-0019, levels: [3], is: deity }
              - { sections: 0020-0029, keyed: true, is: area }
              - { heading: "^Goals${'$'}", is: structural }
              - { is: structural }
        """.trimIndent()
        val headings = listOf(
            aHeading("0001-intro.md", 1, "Chapter 2: Welcome"),
            aHeading("0012-gods.md", 3, "Bane"),
            aHeading("0012-gods.md", 4, "Goals"),
            aHeading("0021-keep.md", 3, "B12. Treasure"),
            aHeading("0021-keep.md", 3, "Treasure"),
            aHeading("0030-spells.md", 3, "Gloom"),
        )
        val expected = listOf(
            "Chapter 2: Welcome: structural structural",
            // The deity Bane does not link to the Bane spell: a rule's kind limits what it matches.
            "Bane: missing deity",
            "Goals: structural structural",
            "B12. Treasure: missing area",
            // A structural rule wins over an entity that only shares the heading's name.
            "Treasure: structural structural",
            "Gloom: structural structural",
        )

        // When
        val actual = classified(headings, rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule's match is tried before moving on and a heading no rule decides is unclassified`() {
        // Given
        val headings = listOf(aHeading("0001-a.md", 2, "Gloom Spells"), aHeading("0002-b.md", 2, "Nowhere"))
        val expected = listOf("Gloom Spells: linked hb:spell/gloom", "Nowhere: missing unclassified")

        // When
        val actual = classified(headings, "rules:\n  - { heading: Spells${'$'}, match: [spell] }\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a structural rule links a heading only to the kinds it matches, or by an explicit link`() {
        // Given
        val headings = listOf("Gloom", "Treasure", "Rage").map { aHeading("0001-a.md", 2, it) }
        val rules = "rules:\n  - { match: [spell], is: structural }\nlinks:\n  \"bk/0001-a.md#Rage\": [hb:feature/barbarian-rage]\n"
        val expected = listOf("Gloom: linked hb:spell/gloom", "Treasure: structural structural", "Rage: linked hb:feature/barbarian-rage")

        // When
        val actual = classified(headings, rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's heading links to its reprint where a rule names that edition`() {
        // Given
        val headings = listOf("Rage", "Bard", "Nowhere").map { aHeading("0001-a.md", 2, it) }
        val expected = listOf(
            listOf("Rage: linked old:spell/rage", "Bard: linked hb:class/bard", "Nowhere: missing class"),
            listOf("Bard: missing class"),
        )

        // When
        val actual = listOf(
            classified(headings, "rules:\n  - { match: any, reprints: new, is: class }\n", book = "ob", edition = OLD),
            classified(headings.filter { it.text == "Bard" }, "rules:\n  - { is: class }\n", book = "ob", edition = OLD),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a family with one stat block is linked and a mapped site is named`() {
        // Given
        val rules = """
            rules:
              - { levels: [2], heading: ^Glimmer, family: monster, is: monster-family }
              - { levels: [2], site: place, is: structural }
              - { is: structural }
        """.trimIndent()
        val headings = listOf(
            aHeading("0001-a.md", 2, "Glimmerwing"),
            aHeading("0001-a.md", 3, "Glimmerwing Lore"),
            aHeading("0002-b.md", 2, "Glimmerwing"),
            aHeading("0002-b.md", 3, "Ash-kin Stalker"),
            aHeading("0002-b.md", 3, "Rage"),
            aHeading("0003-c.md", 2, "Old Mill"),
            aHeading("0003-c.md", 3, "Mill Features"),
            aHeading("0004-d.md", 2, "Old Road"),
        )
        val expected = listOf(
            "Glimmerwing: linked mm:monster/glimmerwing",
            "Glimmerwing Lore: structural structural",
            "Glimmerwing: missing monster-family",
            "Ash-kin Stalker: structural structural",
            "Rage: structural structural",
            "Old Mill: missing place",
            "Mill Features: structural structural",
            "Old Road: structural structural",
        )

        // When
        val actual = classified(headings, rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entity naming a heading or the coverage file's link decides first`() {
        // Given
        val headings = listOf(aHeading("0001-a.md", 2, "Dark Lord", "bk/0001-a"), aHeading("0001-a.md", 3, "The Sly One", "bk/0001-a#the-sly-one"))
        val rules = "rules:\n  - { is: npc }\nlinks:\n  bk/0001-a#the-sly-one: [mm:monster/glimmerwing]\n"
        val expected = listOf("Dark Lord: linked hb:spell/gloom", "The Sly One: linked mm:monster/glimmerwing")

        // When
        val actual = classified(headings, rules, linkedBy = mapOf("bk/0001-a" to listOf("hb:spell/gloom")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading is linked to every entity naming it and every one its coverage file links it to, each once`() {
        // Given
        val headings = listOf(aHeading("0001-a.md", 2, "Dusk and Bane", "bk/0001-a"))
        val rules = "links:\n  bk/0001-a: [hb:spell/bane, hb:spell/none, hb:condition/dizzy, hb:spell/gloom]\n"
        val expected = listOf("Dusk and Bane: linked hb:spell/gloom hb:class/bard hb:spell/bane hb:condition/dizzy")

        // When
        val actual = classified(headings, rules, linkedBy = mapOf("bk/0001-a" to listOf("hb:spell/gloom", "hb:class/bard")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each heading has an id from its file and its words`() {
        // Given
        val expected = listOf("bk/0003-keep 2", "bk/0003-keep#gate 3", "bk/0003-keep#gate-2 3")

        // When
        val actual = headingsOf("bk", "0003-keep.md", "## Keep\ntext\n### **Gate**\n### Gate\n").map { "${it.id} ${it.level}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule's sections hold both ends of their range`() {
        // Given
        val headings = listOf(aHeading("0010-a.md", 2, "Nowhere One"), aHeading("0019-b.md", 2, "Nowhere Two"), aHeading("0020-c.md", 2, "Nowhere Three"))
        val expected = listOf("Nowhere One: missing deity", "Nowhere Two: missing deity", "Nowhere Three: structural structural")

        // When
        val actual = classified(headings, "rules:\n  - { sections: 0010-0019, is: deity }\n  - { is: structural }\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a site is named by the keyed areas below it`() {
        // Given
        val headings = listOf(aHeading("0001-a.md", 2, "Old Keep"), aHeading("0001-a.md", 3, "A1. Gate"))
        val expected = listOf("Old Keep: missing place", "A1. Gate: structural structural")

        // When
        val actual = classified(headings, "rules:\n  - { levels: [2], site: place, is: structural }\n  - { is: structural }\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading's body is what the book prints under it up to the next heading with no words before the first`() {
        // Given
        val markdown = "Before any heading\n# Keep\n\n  The gate stands.\nIts bars are rusted.  \n## *_*\n#\n### Gate\n"
        val expected = listOf("The gate stands.\nIts bars are rusted.  \n## *_*\n#", "")

        // When
        val actual = headingsOf("bk", "0003-keep.md", markdown).map { it.body }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading called structural that prints a roll table no entry links is missing its table`() {
        // Given
        val rolled = "Pick one.\n\n| **d4** | Omen |\n|---|---|\n| 1 | A crow |\n| 2-4 | Rain |"
        val headings = listOf(
            aHeading("0001-a.md", 2, "Omens", body = rolled),
            aHeading("0001-a.md", 3, "Linked Omens", body = rolled),
            aHeading("0001-a.md", 3, "Prices", body = "| Level | Cost |\n|---|---|\n| 1 | 2 gp |"),
            aHeading("0001-a.md", 3, "Second Table", body = "| Level | Cost |\n|---|---|\n| 1 | 2 gp |\n\n| 1d100 | Find |\n|---|---|\n| 1-100 | Coin |"),
            aHeading("0001-a.md", 3, "Die in a Row", body = "| Level | Cost |\n|---|---|\n| d6 | 2 gp |"),
            aHeading("0001-a.md", 3, "Chapter 9: Omens", body = "| d% | Omen |\n|---|---|\n| 1-100 | A crow |"),
        )
        val expected = listOf(
            "Omens: missing table",
            "Linked Omens: linked hb:spell/gloom",
            "Prices: structural structural",
            "Second Table: missing table",
            "Die in a Row: structural structural",
            "Chapter 9: Omens: missing table",
        )

        // When
        val actual = classified(headings, "rules:\n  - { is: structural }\nlinks:\n  \"bk/0001-a.md#Linked Omens\": [hb:spell/gloom]\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading called structural that prints a stat block no entry links is missing its monster`() {
        // Given
        val headings = listOf(
            aHeading("0001-a.md", 4, "New Print", body = "Small Beast\n\n**AC** 12 **Initiative** +2 (12)\n\n**HP** 9 (2d8)\n\n**Speed** 30 ft."),
            aHeading("0001-a.md", 4, "Old Print", body = "**Armor Class **12 (hide)\n\n**Hit Points** 9 (2d8)\n\n**Speed** 30 ft."),
            aHeading("0001-a.md", 4, "Bare Print", body = "Armor Class 12\nHit Points 9 (2d8)\nSpeed 30 ft."),
            aHeading("0001-a.md", 4, "Boxed Print", body = "> **AC** 12\n>\n> **HP** 9\n>\n> **Speed** 30 ft."),
            aHeading("0001-a.md", 4, "Ship in a Table", body = "| **AC:** 12 | **Crew:** 2 |\n|---|---|\n| **HP:** 90 | **Cargo:** 1 ton |\n| **Speed:** 8 mph | |"),
            aHeading("0001-a.md", 4, "Summoned Shade", body = "**AC** 12\n\n**HP** half its summoner's\n\n**Speed** 30 ft."),
            aHeading("0001-a.md", 2, "Chapter 9: Shades", body = "**AC** 12\n\n**HP** 9\n\n**Speed** 30 ft."),
            aHeading("0001-a.md", 4, "Linked Reprint", body = "**AC** 12\n\n**HP** 9\n\n**Speed** 30 ft."),
        )
        val expected = headings.dropLast(1).map { "${it.text}: missing monster" } + "Linked Reprint: linked mm:monster/glimmerwing"

        // When
        val actual = classified(headings, "rules:\n  - { is: structural }\nlinks:\n  \"bk/0001-a.md#Linked Reprint\": [mm:monster/glimmerwing]\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading a rule says names an entity stays missing that entity, whatever stat block it prints`() {
        // Given
        val headings = listOf(aHeading("0001-a.md", 3, "Mill of Dusk", body = "**AC** 12\n\n**HP** 9\n\n**Speed** 30 ft."))
        val expected = listOf("Mill of Dusk: missing place")

        // When
        val actual = classified(headings, "rules:\n  - { is: place }\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a structural heading that prints a stat block and a roll table is missing its monster`() {
        // Given
        val body = "**AC** 12\n\n**HP** 9\n\n**Speed** 30 ft.\n\n| d4 | Mood |\n|---|---|\n| 1-4 | Sour |"
        val headings = listOf(aHeading("0001-a.md", 3, "Moody Shade", body = body))
        val expected = listOf("Moody Shade: missing monster")

        // When
        val actual = classified(headings, "rules:\n  - { is: structural }\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading that explains a stat block, or gives an object only some of one, stays structural`() {
        // Given
        val headings = listOf(
            aHeading("0001-a.md", 3, "Reading One", body = "***AC, HP, and Speed.*** These lines come first.\n\n***Hit Points.*** What it can take.\n\n***Speed.*** How far it goes."),
            aHeading("0001-a.md", 3, "Sturdy Door", body = "**Armor Class:** 15 **Hit Points:** 20\n\nIt has no Speed."),
            aHeading("0001-a.md", 3, "Sturdy Gate", body = "**AC** 15\n\n**HP** 20"),
            aHeading("0001-a.md", 3, "Rolling Cart", body = "**AC** 15\n\n**Speed** 30 ft."),
            aHeading("0001-a.md", 3, "Borrowed Mount", body = "**AC** 12\n\n**HP** 9\n\n**Speed** as its rider's."),
            aHeading("0001-a.md", 3, "Slow Ghost", body = "**HP** 9\n\n**Speed** 30 ft.\n\nIts AC 12 is told in prose."),
        )
        val expected = headings.map { "${it.text}: structural structural" }

        // When
        val actual = classified(headings, "rules:\n  - { is: structural }\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll table's die is its whole first heading cell, in either case`() {
        // Given
        val headings = listOf(
            aHeading("0001-a.md", 3, "Upper Die", body = "| D8 | Omen |\n|---|---|\n| 1-8 | Rain |"),
            aHeading("0001-a.md", 3, "Damage Dice", body = "| 2d6 Damage | Level |\n|---|---|\n| 7 | 1 |"),
        )
        val expected = listOf("Upper Die: missing table", "Damage Dice: structural structural")

        // When
        val actual = classified(headings, "rules:\n  - { is: structural }\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading a rule says names an entity stays missing that entity, whatever table it prints`() {
        // Given
        val headings = listOf(aHeading("0001-a.md", 3, "Ward of Dusk", body = "| d4 | Omen |\n|---|---|\n| 1-4 | Rain |"))
        val expected = listOf("Ward of Dusk: missing deity")

        // When
        val actual = classified(headings, "rules:\n  - { heading: \"^Ward\", is: deity }\n  - { is: structural }\n")

        // Then
        assertEquals(expected, actual)
    }

    // The library's read-aloud mark is no word the book prints, so a body leaves its line out and keeps the quote's own.
    @Test
    fun `a heading's body leaves out the read-aloud mark and keeps the quote`() {
        // Given
        val markdown = "## Keep\n\n> [!read-aloud]\n> The gate creaks.\n\n> A sidebar's note.\n"
        val expected = listOf("> The gate creaks.\n\n> A sidebar's note.")

        // When
        val actual = headingsOf("bk", "0003-keep.md", markdown).map { it.body }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading's emphasis is not part of its words`() {
        // Given
        val expected = listOf("Bold x c")

        // When
        val actual = headingsOf("bk", "0001-a.md", "# **Bold** _x_ `c`\n").map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    // A heading of the made-up book bk.
    private fun aHeading(file: String, level: Int, text: String, id: String = "bk/$file#$text", body: String = "") =
        Heading(id, "bk", file, level, text, body)

    // What each of [headings] is, as "<text>: <status> <entity or kind>", by the [rules] written.
    private fun classified(
        headings: List<Heading>,
        rules: String,
        book: String = "bk",
        edition: String = NEW,
        linkedBy: Map<String, List<String>> = emptyMap(),
    ): List<String> {
        val coverage = when (val read = CoverageFile.of(yamlOf(rules))) {
            is Decoded.Read -> read.value
            is Decoded.Refused -> error(read.flaws.joinToString { it.message })
        }
        return classifyBook(book, edition, coverage, headings, index, linkedBy).map { verdict ->
            when (verdict) {
                is Verdict.Linked -> "${verdict.heading.text}: linked ${verdict.entities.joinToString(" ") { it.id }}"
                is Verdict.Structural -> "${verdict.heading.text}: structural structural"
                is Verdict.Missing -> "${verdict.heading.text}: missing ${verdict.kind}"
            }
        }
    }
}

/** The YAML [text] read. */
internal fun yamlOf(text: String) = when (val document = YamlDocument.of(text)) {
    is YamlDocument.Read -> document.yaml
    is YamlDocument.Unreadable -> error(document.reason)
}
