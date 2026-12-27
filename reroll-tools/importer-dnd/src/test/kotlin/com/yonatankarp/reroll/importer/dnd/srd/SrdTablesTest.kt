package com.yonatankarp.reroll.importer.dnd.srd

import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD's tables read back from the text where its extract set their cells out of order.
class SrdTablesTest {
    @Test
    fun `a table of rolls to 00 reads its last range as ending on the hundredth face`() {
        // Given
        val lines = (
            "1d100\n\nResult\n\n01–60\n\nNothing happens.\n\n61–00\n\nA cloud of smoke appears, and the\n" +
                "smoke lasts a minute.\n\nRings"
            ).split("\n")
        val expected = listOf(
            "| 1d100 | Result |\n|---|---|\n| 01–60 | Nothing happens. |\n| 61–00 | A cloud of smoke appears, and the smoke lasts a minute. |",
        )

        // When
        val actual = readTables(lines)

        // Then
        assertEquals(listOf(expected), actual)
    }

    @Test
    fun `a die set on one line with its column's label reads as the die over that column`() {
        // Given
        val lines = (
            "1d4 Ray\n\n1\n\nRed. The target takes Fire damage, and the\nray ends.\n\n2\n\nOrange\n\n3\n\nYellow\n\n4\n\n" +
                "Green\n\nRings"
            ).split("\n")
        val expected = listOf(
            "| 1d4 | Ray |\n|---|---|\n| 1 | Red. The target takes Fire damage, and the ray ends. |\n| 2 | Orange |\n| 3 | Yellow |\n" +
                "| 4 | Green |",
        )

        // When
        val actual = readTables(lines)

        // Then
        assertEquals(listOf(expected), actual)
    }

    @Test
    fun `a header said again lower down where the table goes on over a page is left out`() {
        // Given
        val cells = listOf("Item", "Cost", "Torch", "1 CP", "Rope", "1 GP", "Item", "Cost", "Lamp", "5 SP")
        val expected = listOf(listOf("Item", "Cost"), listOf("Torch", "1 CP"), listOf("Rope", "1 GP"), listOf("Lamp", "5 SP"))

        // When
        val actual = rowsOfCells(cells)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page's number that goes on counting a table's rows is kept`() {
        // Given
        val text = "=== page 26 ===\n25\nA silver ring\n26\nA glass eye"
        val expected = listOf("", "25", "A silver ring", "26", "A glass eye")

        // When
        val actual = linesOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class's labels run together are split into its columns`() {
        // Given
        val cells = listOf(
            "Proficiency Level Bonus Class Features", "Sorcery Points", "1", "+2", "Spellcasting", "—",
            "2", "+2", "Font of Magic", "2", "3", "+2", "Sorcerer Subclass", "3",
        )
        val expected = listOf(
            listOf("Level", "Proficiency Bonus", "Class Features", "Sorcery Points"),
            listOf("1", "+2", "Spellcasting", "—"),
            listOf("2", "+2", "Font of Magic", "2"),
            listOf("3", "+2", "Sorcerer Subclass", "3"),
        )

        // When
        val actual = rowsOfCells(cells)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a label run on into a row's cell goes back to the empty header cell over its column`() {
        // Given
        val features = listOf(
            "Spellcasting, Favored Enemy, Weapon Mastery", "Deft Explorer, Fighting Style", "Ranger Subclass",
            "Ability Score Improvement", "Extra Attack", "Roving", "Subclass feature", "Ability Score Improvement", "Expertise",
            "Tireless", "Subclass feature", "Ability Score Improvement", "Relentless Hunter", "Nature’s Veil", "Subclass feature",
            "Ability Score Improvement", "Precise Hunter", "Feral Senses", "Epic Boon", "Foe Slayer",
        )
        val rows = features.mapIndexed { at, feature -> listOf("${at + 1}", "+${2 + at / 4}", feature) }
        val cells = listOf("Level", "Proficiency Bonus") + rows.flatMapIndexed { at, row ->
            if (at == 15) row.dropLast(1) + "${row.last()} Class Features" else row
        }
        val expected = listOf(listOf("Level", "Proficiency Bonus", "Class Features")) + rows

        // When
        val actual = rowsOfCells(cells)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a left half's labels set on one line before the labels themselves are read once`() {
        // Given
        val cells = listOf(
            "AC Substance", "AC", "Substance", "11", "Cloth, paper, rope", "19", "Iron, steel", "13",
            "Crystal, glass, ice", "21", "Mithral", "15", "Wood",
        )
        val expected = listOf(
            listOf("AC", "Substance"),
            listOf("11", "Cloth, paper, rope"),
            listOf("13", "Crystal, glass, ice"),
            listOf("15", "Wood"),
            listOf("19", "Iron, steel"),
            listOf("21", "Mithral"),
        )

        // When
        val actual = rowsOfCells(cells)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whole rows before the first count are rows under the header`() {
        // Given
        val cells = listOf(
            "Spell Level", "Time", "Cost", "Cantrip", "1 day", "15 GP", "1", "1 day", "25 GP", "2", "3 days",
            "100 GP", "3", "5 days", "150 GP",
        )
        val expected = listOf(
            listOf("Spell Level", "Time", "Cost"),
            listOf("Cantrip", "1 day", "15 GP"),
            listOf("1", "1 day", "25 GP"),
            listOf("2", "3 days", "100 GP"),
            listOf("3", "5 days", "150 GP"),
        )

        // When
        val actual = rowsOfCells(cells)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slot label the text set without its rules reads as the slot levels over their columns`() {
        // Given
        val lines = listOf("Multiclass Spellcaster:", "Spell Slots per Spell Level", "Level", "", "1", "", "2", "", "3", "") +
            (1..20).flatMap { level -> listOf("$level", "") + slotsAt(level).flatMap { listOf(it, "") } }
        val expected = "| Level | 1 | 2 | 3 |\n|---|---|---|---|\n" + (1..20).joinToString("\n") { level ->
            "| $level | " + slotsAt(level).joinToString(" | ") + " |"
        }

        // When
        val actual = tableBlocks(lines)

        // Then
        assertEquals(listOf("#### Multiclass Spellcaster: Spell Slots per Spell Level", expected), actual)
    }

    @Test
    fun `a ruled label over some columns run on into the first is a line over the table`() {
        // Given
        val cells = listOf(
            "Party’s Level", "——— Encounter Difficulty ——— Low", "Moderate", "High", "1", "50", "75", "100",
            "2", "100", "150", "200", "3", "150", "225", "400",
        )
        val expected = listOf(
            "Encounter Difficulty",
            "| Party’s Level | Low | Moderate | High |\n|---|---|---|---|\n| 1 | 50 | 75 | 100 |\n| 2 | 100 | 150 | 200 |\n" +
                "| 3 | 150 | 225 | 400 |",
        )

        // When
        val actual = tableBlocks(cells.flatMap { listOf(it, "") }.dropLast(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a two-label table said again over its rows reads each name with its sentence`() {
        // Given
        val names = listOf("Attack", "Dash", "Disengage", "Dodge")
        val sentences = listOf(
            "Attack with a weapon or an Unarmed Strike.", "For the rest of the turn, give yourself extra movement.",
            "Your movement doesn’t provoke Opportunity Attacks.", "Until the start of your next turn, attack rolls against you have Disadvantage.",
        )
        val rows = names.zip(sentences).flatMap { (name, sentence) -> listOf("", name, "", sentence) }
        val lines = listOf("Actions", "Action", "", "Summary") + rows.take(8) + listOf("", "Action", "", "Summary") + rows.drop(8) +
            listOf("", "Some prose follows here, a sentence long and done.")
        val expected = "#### Actions\n\n| Action | Summary |\n|---|---|\n" + names.zip(sentences).joinToString("\n") { (name, sentence) -> "| $name | $sentence |" }

        // When
        val actual = readTables(lines)

        // Then
        assertEquals(listOf(expected), actual.map { it.joinToString("\n\n") })
    }

    @Test
    fun `every mend stands for a table of the shipped text`() {
        // Given
        val root = generateSequence(java.io.File("").canonicalFile) { it.parentFile }.first { java.io.File(it, "sources/srd52/text").isDirectory }
        val library = java.io.File(root, "plugins/rules/srd52/library").listFiles().orEmpty().filter { it.name.endsWith(".md") }
            .joinToString("\n") { it.readText() }
        val expected = TABLE_MENDS.map { true }

        // When
        val actual = TABLE_MENDS.map { mend -> markdownTable(mend.rows) in library }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cell set before the slot label and the levels after its first are read into their rows`() {
        // Given
        val rows = (1..20).map { level -> listOf(if (level < 3) "—" else "2", "${level + 1}", "2") + List(4) { "—" } }
        val cells = listOf("Channel Divinity", "Prepared Spells", rows[0][0], "—Spell Slots per Spell Level— 1", "2", "3", "4", "5") +
            rows[0].drop(1) + rows.drop(1).flatten()
        val expected = listOf(
            "#### Spell Slots per Spell Level",
            markdownTable(listOf(listOf("Channel Divinity", "Prepared Spells", "1", "2", "3", "4", "5")) + rows),
        )

        // When
        val actual = tableBlocks(cells.flatMap { listOf(it, "") }.dropLast(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line of more than three words is no name of a two-label table`() {
        // Given
        val names = listOf("Attack With A Weapon", "Dash", "Disengage", "Dodge")
        val sentences = listOf(
            "Attack with a weapon or an Unarmed Strike.", "For the rest of the turn, give yourself extra movement.",
            "Your movement doesn’t provoke Opportunity Attacks.", "Until the start of your next turn, attack rolls against you have Disadvantage.",
        )
        val rows = names.zip(sentences).flatMap { (name, sentence) -> listOf("", name, "", sentence) }
        val lines = listOf("Actions", "Action", "", "Summary") + rows + listOf("", "Action", "", "Summary", "", "Some prose follows here, a sentence long and done.")

        // When
        val actual = lineTablesIn(lines)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a name of two or three words is still a name of a two-label table`() {
        // Given
        val names = listOf("Iron Wall", "Falling Leaf Step", "Quiet Moon", "Red Kite Turn")
        val sentences = listOf(
            "Plant your feet and let the blows land on your shield.", "Drop low and slip past the one in front of you.",
            "Stand so still that a watcher looks past you.", "Wheel about and face whoever came up behind you.",
        )
        val rows = names.zip(sentences).flatMap { (name, sentence) -> listOf("", name, "", sentence) }
        val lines = listOf("Stances", "Stance", "", "Effect") + rows.take(8) + listOf("", "Stance", "", "Effect") + rows.drop(8) +
            listOf("", "Some prose follows here, a sentence long and done.")
        val expected = "#### Stances\n\n| Stance | Effect |\n|---|---|\n" + names.zip(sentences).joinToString("\n") { (name, sentence) -> "| $name | $sentence |" }

        // When
        val actual = readTables(lines)

        // Then
        assertEquals(listOf(expected), actual.map { it.joinToString("\n\n") })
    }

    @Test
    fun `a spell's row over more than sixteen lines ends its spell list`() {
        // Given
        val lines = listOf("Level 1 Wizard Spells", "", "Alarm", "", "Abjuration", "", "R", "", "Shield") + List(16) { "" } +
            listOf("Abjuration", "", "—", "", "Some prose follows here, a sentence long and done.")
        val expected = listOf(0..6)

        // When
        val actual = lineTablesIn(lines)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part's heading after a table takes the paragraph set wide before it off the table`() {
        // Given
        val lines = listOf(
            "Ability", "", "Attack Type", "", "Strength", "", "Melee attack with a weapon", "", "Dexterity", "",
            "Ranged attack with a weapon", "", "Varies", "", "Spell attack", "",
            "Some features let you use different ability modifiers", "from those listed. For example, the Finesse property",
            "(see “Equipment”) lets you use Strength or Dexterity with a weapon that has that property.", "", "Proficiency Bonus", "",
            "You add your Proficiency Bonus to your attack roll", "when you attack using a weapon you have proficiency with, as well as when you attack with a spell.",
            "See “Proficiency” later in “Playing the Game” for", "more information about weapon proficiencies.",
        )
        val expected = listOf(0..14)

        // When
        val actual = tableRunsIn(lines, null)

        // Then
        assertEquals(expected, actual)
    }

    // The tables of [lines], each its Markdown blocks.
    private fun readTables(lines: List<String>): List<List<String>> = tableRunsIn(lines, null).map { tableBlocks(lines.slice(it)) }

    // A full caster's slots of levels 1 to 3 at [level].
    private fun slotsAt(level: Int): List<String> = when (level) {
        1 -> listOf("2", "—", "—")
        2 -> listOf("3", "—", "—")
        3 -> listOf("4", "2", "—")
        4 -> listOf("4", "3", "—")
        else -> listOf("4", "3", "2")
    }
}
