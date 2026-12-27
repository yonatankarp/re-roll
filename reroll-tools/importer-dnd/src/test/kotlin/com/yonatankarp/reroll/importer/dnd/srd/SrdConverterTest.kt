package com.yonatankarp.reroll.importer.dnd.srd

import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD's text made Markdown, piece by piece: its pages' leftovers, its tables, its stat blocks and its paragraphs.
class SrdConverterTest {
    @Test
    fun `a page's marker number and footer are left out of its lines`() {
        // Given
        val text = "=== page 12 ===\nResting\n12\nSystem Reference Document 5.2.1\nA rest of 12 hours."
        val expected = listOf("", "Resting", "A rest of 12 hours.")

        // When
        val actual = linesOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ability rows set on one line are split and numbers set apart are put back`() {
        // Given
        val text = "Str 12 +1 +1 Int 3 −4 −4\nDex 15\nWis 12\nMOD SAVE\n+2 +2\n+1 +1"
        val expected = listOf("Str 12 +1 +1", "Int 3 −4 −4", "Dex 15 +2 +2", "Wis 12 +1 +1", "", "")

        // When
        val actual = linesOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's abilities read across its columns are one table from str to cha`() {
        // Given
        val blocks = listOf(
            "*Medium Beast, Unaligned*", "Str 12 +1 +1", "Int 3 −4 −4", "Dex 15 +2 +2", "Wis 12 +1 +1",
            "Con 12 +1 +1", "Cha 6 −2 −2", "#### Traits",
        )
        val expected = listOf(
            "*Medium Beast, Unaligned*",
            "$ABILITY_HEADER\n|---|---|---|---|\n| Str | 12 | +1 | +1 |\n| Dex | 15 | +2 | +2 |\n| Con | 12 | +1 | +1 |\n" +
                "| Int | 3 | −4 | −4 |\n| Wis | 12 | +1 | +1 |\n| Cha | 6 | −2 | −2 |",
            "#### Traits",
        )

        // When
        val actual = withAbilityTable(blocks)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table set as short runs between blank lines is found and the prose around it is not`() {
        // Given
        val lines = (
            "A long paragraph that says what the table below is for, at more than fifteen words of length in all.\n\n" +
                "Level\n\nBonus\n\n1\n\n+2\n\n5\n\n+3"
            ).split("\n")
        val expected = listOf(2 until lines.size)

        // When
        val actual = tableRunsIn(lines, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table's runs are its caption and rows cut where its first column counts up`() {
        // Given
        val lines = "Proficiency Bonus\nLevel\n\nBonus\n\n1st\n\n+2\n\n5th\n\n+3\n\n9th\n\n+4".split("\n")
        val expected = listOf("#### Proficiency Bonus", "| Level | Bonus |\n|---|---|\n| 1st | +2 |\n| 5th | +3 |\n| 9th | +4 |")

        // When
        val actual = tableBlocks(lines)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table set in two halves side by side gives the left half's rows then the right's`() {
        // Given
        val cells = listOf("d4", "d4", "1", "2", "3", "4")
        val expected = listOf(listOf("d4"), listOf("1"), listOf("3"), listOf("2"), listOf("4"))

        // When
        val actual = rowsOfCells(cells)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run of priced entries is set as run-in paragraphs`() {
        // Given
        val lines = "Ball Bearings (1 GP)\n\nA pouch of tiny balls.\n\nBasket (4 SP)\n\nA basket holds 40 pounds.".split("\n")
        val expected = listOf("***Ball Bearings (1 GP).*** A pouch of tiny balls.", "***Basket (4 SP).*** A basket holds 40 pounds.")

        // When
        val actual = tableBlocks(lines)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run-in heading starts its own paragraph and is set in bold italics`() {
        // Given
        val lines = listOf("Cover makes a target harder to hit.", "Half Cover. A target has half cover if an", "obstacle blocks half of it.")
        val expected = listOf("Cover makes a target harder to hit.", "***Half Cover.*** A target has half cover if an obstacle blocks half of it.")

        // When
        val actual = paragraphsOf(lines, statBlock = false, entry = null).map { styled(it, statBlock = false, entry = null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paragraph a heading cut off runs on into the last one left unended`() {
        // Given
        val before = mutableListOf("A Short Rest lasts at least")
        val blocks = mutableListOf("an hour.", "***Rest.*** It ends.")
        val expected = listOf("A Short Rest lasts at least an hour.") to listOf("***Rest.*** It ends.")

        // When
        mendCuts(blocks, listOf(before))
        val actual = before.toList() to blocks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass heading the text broke over lines is put on one`() {
        // Given
        val lines = listOf("Barbarian Subclass: Path of", "the Berserker", "Channel Rage into Violent Fury")
        val expected = listOf("Barbarian Subclass: Path of the Berserker", "Channel Rage into Violent Fury")

        // When
        val actual = subclassLines(lines)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class's sections are under its name and a subclass's under both, a heading with nothing under it left out`() {
        // Given
        val prose = "is said over three lines of the page, as a paragraph of prose is set out in the book's text.\n" +
            "Its lines are long, and none of them is a cell of a table that the text has set apart.\n" +
            "So it is read as a paragraph."
        val text = "Bard\nCore Bard Traits\nA bard $prose\n\nSpellcasting\nThis $prose\n\n" +
            "Bard Subclass: College of Lore\nPlumb the Depths of Magical Knowledge\n\nBonus Proficiencies\nThis $prose\n"
        val expected = listOf(
            listOf("Classes", "Bard", "Core Bard Traits"),
            listOf("Classes", "Bard", "Spellcasting"),
            listOf("Classes", "Bard", "College of Lore"),
            listOf("Classes", "Bard", "College of Lore", "Bonus Proficiencies"),
        )

        // When
        val actual = srdLibrary { if (it == SrdChapter.Classes.file) text else "" }.entries.map { it.path }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trap's name too long for a heading elsewhere heads its own section of the toolbox over its kind line`() {
        // Given
        val prose = "is said over three lines of the page, as a paragraph of prose is set out in the book's text.\n" +
            "Its lines are long, and none of them is a cell of a table that the text has set apart.\n" +
            "So it is read as a paragraph."
        val text = "Snares\nThis $prose\n\nCollapsing Ceiling of the Forgotten Vault\nNuisance Trap (Levels 1–4)\nThis $prose\n"
        val expected = listOf("Snares", "Collapsing Ceiling of the Forgotten Vault")

        // When
        val actual = srdLibrary { if (it == SrdChapter.GameplayToolbox.file) text else "" }.entries.map { it.path.last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table of rolls printed in halves is read by its ranges each beside its result`() {
        // Given
        val cells = listOf("1d100", "Plane", "1d100", "Plane", "01–40 Abyss", "71–00 Limbo", "41–55", "Arborea", "56–70 Hades")
        val expected = listOf(
            listOf("1d100", "Plane"), listOf("01–40", "Abyss"), listOf("41–55", "Arborea"), listOf("56–70", "Hades"), listOf("71–00", "Limbo"),
        )

        // When
        val actual = rowsOfCells(cells)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table ten cells wide is read so when its header and every row are`() {
        // Given
        val header = listOf("Level") + (1..9).map { "$it" }
        val rows = (1..20).map { level -> listOf("$level") + List(9) { if (it < (level + 1) / 2) "2" else "—" } }
        val expected = listOf(header) + rows

        // When
        val actual = rowsOfCells(header + rows.flatten())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a header the text set at a paragraph's end with no blank line opens the table after it`() {
        // Given
        val lines = (
            "While holding the staff, you can cast one of\nthe spells on the following table from it, using your\n" +
                "spell save DC. The table indicates how many charges\nyou must expend to cast the spell.\nSpell\n\nCost\n\nKnock\n\n2\n\nLight\n\n0\n\n" +
                "Spell\n\nCost\n\nWeb\n\n2"
            ).split("\n")
        val expected = listOf("| Spell | Cost |\n|---|---|\n| Knock | 2 |\n| Light | 0 |\n| Web | 2 |")

        // When
        val actual = tableRunsIn(lines, null).map { tableBlocks(lines.slice(it)) }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action whose name ends in its use starts its own paragraph after the damage line before it`() {
        // Given
        val lines = listOf(
            "Bite. Melee Attack Roll: +5, reach 5 ft. Hit: 10 (2d6 + 3) Slashing damage plus 3 (1d6) Acid damage.",
            "Acid Spray (Recharge 5–6). Dexterity Saving Throw: DC 12, each creature in a Line.",
        )
        val expected = listOf(
            "***Bite.*** Melee Attack Roll: +5, reach 5 ft. Hit: 10 (2d6 + 3) Slashing damage plus 3 (1d6) Acid damage.",
            "***Acid Spray (Recharge 5–6).*** Dexterity Saving Throw: DC 12, each creature in a Line.",
        )

        // When
        val actual = paragraphsOf(lines, statBlock = true, entry = null).map { styled(it, statBlock = true, entry = null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage type a page set apart goes back after its roll`() {
        // Given
        val blocks = mutableListOf("***Thunderclap.*** Failure: 10 (3d6)", "Thunder damage, and the target has the Deafened condition.")
        val expected = listOf("***Thunderclap.*** Failure: 10 (3d6) Thunder damage, and the target has the Deafened condition.")

        // When
        mendCuts(blocks, emptyList())

        // Then
        assertEquals(expected, blocks.toList())
    }

    @Test
    fun `a magic item whose kind line wraps at its list of weapons heads a section of its own`() {
        // Given
        val prose = "You gain a bonus to attack rolls and damage rolls made with this magic weapon, which hums."
        val text = "Dagger of Venom\n\nWeapon (Dagger), Rare\n$prose\n\nDancing Sword\n\nWeapon (Greatsword, Longsword, Rapier, Scimitar, or\n" +
            "Shortsword), Very Rare (Requires Attunement)\n$prose\n"
        val expected = listOf(listOf("Magic Items", "Dagger of Venom"), listOf("Magic Items", "Dancing Sword"))

        // When
        val actual = srdLibrary { if (it == SrdChapter.MagicItems.file) text else "" }.entries.map { it.path }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bullets the text set on lines of their own go before the items they mark`() {
        // Given
        val text = "The following interruptions:\n•\n•\n\nRolling Initiative\nTaking any damage"
        val expected = listOf("The following interruptions:", "", "", "", "• Rolling Initiative", "• Taking any damage")

        // When
        val actual = linesOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's labelled line the page wrapped is one paragraph`() {
        // Given
        val lines = listOf(
            "Casting Time: Reaction, which you take when you see a", "creature casting a spell with",
            "Verbal, Somatic, or Material components", "Range: 60 feet", "Component: S", "Duration: Instantaneous", "",
            "You attempt to interrupt a creature.",
        )
        val expected = listOf(
            "**Casting Time:** Reaction, which you take when you see a creature casting a spell with Verbal, Somatic, or Material components",
            "**Range:** 60 feet", "**Component:** S", "**Duration:** Instantaneous", "You attempt to interrupt a creature.",
        )

        // When
        val actual = paragraphsOf(lines, statBlock = false, entry = null).map { styled(it, statBlock = false, entry = null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table whose count stands after a name keeps each row's name in it`() {
        // Given
        val lines = "Belt\n\nStr.\n\nRarity\n\nHill Belt\n\n21\n\nRare\n\nFrost Belt\n\n23\n\nVery Rare\n\nStorm Belt\n\n29\n\nLegendary".split("\n")
        val expected = listOf("| Belt | Str. | Rarity |\n|---|---|---|\n| Hill Belt | 21 | Rare |\n| Frost Belt | 23 | Very Rare |\n| Storm Belt | 29 | Legendary |")

        // When
        val actual = tableBlocks(lines)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class's starting equipment is the last cell of its core traits`() {
        // Given
        val lines = (
            "Core Barbarian Traits\nPrimary Ability\n\nStrength\n\nHit Point Die\n\nD12 per level\n\nStarting Equipment\n\n" +
                "Choose A or B: (A) Greataxe,\n4 Handaxes, Explorer’s Pack,\nand 15 GP; or (B) 75 GP"
            ).split("\n")
        val expected = listOf(lines.indices)

        // When
        val actual = tableRunsIn(lines, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading and the sentence under it after a table are left out of it`() {
        // Given
        val lines = (
            "Levels\n\nDamage\n\n5–10\n\n10 (3d6)\n\n11–16\n\n21 (6d6)\n\n" +
                "Combat Encounters\nThe following features can make a combat encounter more interesting:"
            ).split("\n")
        val expected = listOf(0..10)

        // When
        val actual = tableRunsIn(lines, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `column labels the text ran into one cell are a column each`() {
        // Given
        val rows = listOf(
            listOf("Barbarian", "15", "13", "14", "10", "12", "8"),
            listOf("Bard", "8", "14", "12", "13", "10", "15"),
            listOf("Cleric", "14", "8", "13", "10", "15", "12"),
            listOf("Druid", "8", "12", "14", "13", "15", "10"),
            listOf("Fighter", "15", "14", "13", "8", "10", "12"),
            listOf("Monk", "12", "15", "13", "10", "14", "8"),
            listOf("Paladin", "15", "10", "13", "8", "12", "14"),
            listOf("Ranger", "12", "15", "13", "8", "14", "10"),
            listOf("Rogue", "12", "15", "13", "14", "10", "8"),
            listOf("Sorcerer", "10", "13", "14", "8", "12", "15"),
            listOf("Warlock", "8", "14", "13", "12", "10", "15"),
            listOf("Wizard", "8", "12", "13", "15", "14", "10"),
        )
        val cells = listOf("Class", "Str.", "Dex. Con. Int.", "Wis.", "Cha.") + rows.flatten()
        val expected = listOf(listOf("Class", "Str.", "Dex.", "Con.", "Int.", "Wis.", "Cha.")) + rows

        // When
        val actual = rowsOfCells(cells)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a header a cell short and said again over a page reads as rows of its full width`() {
        // Given
        val header = listOf("Spell Level Rarity", "Save DC", "Attack Bonus")
        val cells = header + listOf("Cantrip", "Common", "13", "+5", "1", "Common", "13", "+5", "2", "Uncommon", "13", "+5") +
            header + listOf("3", "Uncommon", "15", "+7", "4", "Rare", "15", "+7")
        val expected = listOf(
            listOf("Spell Level", "Rarity", "Save DC", "Attack Bonus"),
            listOf("Cantrip", "Common", "13", "+5"),
            listOf("1", "Common", "13", "+5"),
            listOf("2", "Uncommon", "13", "+5"),
            listOf("3", "Uncommon", "15", "+7"),
            listOf("4", "Rare", "15", "+7"),
        )

        // When
        val actual = rowsOfCells(cells)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table of rolls whose results run over lines and pages is read row by row to the die's last face`() {
        // Given
        val lines = listOf(
            "Some prose comes first.", "", "Potion Miscibility", "1d4", "", "1", "", "Result", "", "Both potions lose their effects, and the",
            "mixture explodes.", "", "2 Both potions lose their effects.", "", "1d4", "", "Result", "", "3–4", "",
            "Both potions work normally.", "", "Rings",
        )
        val expected = listOf(
            "#### Potion Miscibility",
            "| 1d4 | Result |\n|---|---|\n| 1 | Both potions lose their effects, and the mixture explodes. |\n" +
                "| 2 | Both potions lose their effects. |\n| 3–4 | Both potions work normally. |",
        )

        // When
        val actual = tableRunsIn(lines, null).map { tableBlocks(lines.slice(it)) }

        // Then
        assertEquals(listOf(expected), actual)
    }

    @Test
    fun `a table of rolls set in halves side by side is not read line by line`() {
        // Given
        val lines = "1d4\n\nType\n\n1d4\n\nType\n\n1\n\nAcid\n\n3\n\nFire\n\n2\n\nCold\n\n4\n\nForce".split("\n")

        // When
        val actual = lineTablesIn(lines)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a class's core traits are a row for each label the SRD prints, its starting equipment whole`() {
        // Given
        val lines = listOf(
            "Core Fighter Traits", "Primary Ability", "", "Strength or Dexterity", "", "Saving Throw", "Proficiencies", "",
            "Strength and Constitution", "", "Weapon Proficiencies Simple and Martial weapons", "Armor Training", "",
            "Light armor", "", "Starting Equipment", "", "Choose A, B, or C: (A) Chain", "Mail; (B) Scimitar;", "or (C) 155 GP", "",
            "Fighter Features",
        )
        val expected = listOf(
            "#### Core Fighter Traits",
            "| Primary Ability | Strength or Dexterity |\n|---|---|\n| Saving Throw Proficiencies | Strength and Constitution |\n" +
                "| Weapon Proficiencies | Simple and Martial weapons |\n| Armor Training | Light armor |\n" +
                "| Starting Equipment | Choose A, B, or C: (A) Chain Mail; (B) Scimitar; or (C) 155 GP |",
        )

        // When
        val actual = tableRunsIn(lines, null).map { tableBlocks(lines.slice(it)) }

        // Then
        assertEquals(listOf(expected), actual)
    }

    @Test
    fun `a class's columns printed apart are a row a level under their header, cut words before it a paragraph`() {
        // Given
        val numbers = (1..20).flatMap { listOf("${1 + it / 10}", "${2 + it / 7}") }
        val lines = (listOf("l Mind", "", "Second", "Wind", "", "Weapon", "Mastery") + numbers.flatMap { listOf("", it) })
        val expected = listOf("l Mind") +
            ("| Second Wind | Weapon Mastery |\n|---|---|\n" + numbers.chunked(2).joinToString("\n") { "| ${it[0]} | ${it[1]} |" })

        // When
        val actual = tableBlocks(lines)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading over a paragraph after a table is left out of it where its rows are whole without it`() {
        // Given
        val lines = (
            "Class\n\nStr.\n\nBarbarian\n\n15\n\nBard\n\n8\n\nAdjust Ability Scores\n\n" +
                "After assigning your ability scores, adjust them according to your background. Your background lists\n" +
                "three abilities; increase one of those scores by 2 and"
            ).split("\n")
        val expected = listOf(0..10)

        // When
        val actual = tableRunsIn(lines, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a last cell over a paragraph stays in its table where its row needs it`() {
        // Given
        val lines = (
            "Ability\n\nBackground\n\nStrength\n\nSoldier\n\nWisdom\n\nAcolyte\n\nCharisma\n\nAcolyte\n\n" +
                "The background you choose shapes your character's story and the things they learned before they took\n" +
                "up the life of an adventurer, as the backgrounds below show, each with the ability scores it raises, the skills\n" +
                "it trains, the feat it gives and the gear a character starts with"
            ).split("\n")
        val expected = listOf(0..14)

        // When
        val actual = tableRunsIn(lines, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class's spell slot columns take their levels from either side of the numbers`() {
        // Given
        val rows = (1..20).map { level ->
            listOf("${2 + level / 10}", "${level + 1}", "2", if (level > 2) "2" else "—", if (level > 4) "1" else "—")
        }
        val cells = listOf("——Spell Slots per Spell Level——", "Cantrips", "Prepared", "Spells", "1", "2") + rows.flatten() + "3"
        val lines = cells.flatMap { if (it == "Prepared") listOf("", it) else if (it == "Spells") listOf(it) else listOf("", it) }.drop(1)
        val expected = listOf(
            "#### Spell Slots per Spell Level",
            "| Cantrips | Prepared Spells | 1 | 2 | 3 |\n|---|---|---|---|---|\n" + rows.joinToString("\n") { "| " + it.joinToString(" | ") + " |" },
        )

        // When
        val actual = tableBlocks(lines)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table of rolls may have a row for none of its faces before them`() {
        // Given
        val lines = "Standard Languages\n1d4\n\nLanguage\n\n—\n\nCommon\n\n1\n\nDraconic\n\n2–3 Elvish\n4\n\nOrc\n\nMore prose follows here.".split("\n")
        val expected = listOf(
            "#### Standard Languages",
            "| 1d4 | Language |\n|---|---|\n| — | Common |\n| 1 | Draconic |\n| 2–3 | Elvish |\n| 4 | Orc |",
        )

        // When
        val actual = tableRunsIn(lines, null).map { tableBlocks(lines.slice(it)) }

        // Then
        assertEquals(listOf(expected), actual)
    }

    @Test
    fun `a class's feature heading run on from a table's last cell starts after a blank line`() {
        // Given
        val text = "1d10\nLevel 1: Unarmored Defense\nWhile you aren't wearing armor"
        val expected = listOf("1d10", "", "Level 1: Unarmored Defense", "While you aren't wearing armor")

        // When
        val actual = linesOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class's feature headings after a table are left out of it`() {
        // Given
        val lines = (
            "Martial Arts\n\nFocus Points\n\n1d6\n\n—\n\n1d8\n\n2\n\nLevel 1: Unarmored Defense\n" +
                "While you aren't wearing armor or wielding a\nShield, your base Armor Class equals 10\n\nLevel 2: Monk's Focus\n\n" +
                "Your focus and martial training allow you to harness a well\nof extraordinary energy within yourself. This energy is"
            ).split("\n")
        val expected = listOf(0..10)

        // When
        val actual = tableRunsIn(lines, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trap's trigger is labelled in bold as its duration is`() {
        // Given
        val paragraphs = listOf("Trigger: A creature moves onto the pit’s lid", "Duration: Instantaneous")
        val expected = listOf("**Trigger:** A creature moves onto the pit’s lid", "**Duration:** Instantaneous")

        // When
        val actual = paragraphs.map { styled(it, statBlock = false, entry = null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part's heading the text also uses as a table's label heads its paragraph`() {
        // Given
        val lines = listOf(
            "Each ability has its saves.", "", "Proficiency Bonus", "You add your Proficiency Bonus to your saving",
            "throw if you have proficiency in that kind of save.", "", "Difficulty Class", "",
            "The Difficulty Class for a saving throw is determined by the effect that causes it.",
        )
        val expected = listOf(
            "Each ability has its saves.", "#### Proficiency Bonus",
            "You add your Proficiency Bonus to your saving throw if you have proficiency in that kind of save.", "#### Difficulty Class",
            "The Difficulty Class for a saving throw is determined by the effect that causes it.",
        )

        // When
        val actual = paragraphsOf(lines, statBlock = false, entry = null)

        // Then
        assertEquals(expected, actual)
    }
}
