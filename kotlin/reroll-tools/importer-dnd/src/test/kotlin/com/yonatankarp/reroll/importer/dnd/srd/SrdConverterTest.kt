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
        val blocks = listOf("*Medium Beast, Unaligned*", "Str 12 +1 +1", "Int 3 −4 −4", "Dex 15 +2 +2", "Wis 12 +1 +1",
            "Con 12 +1 +1", "Cha 6 −2 −2", "#### Traits")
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
        val lines = ("A long paragraph that says what the table below is for, at more than fifteen words of length in all.\n\n" +
            "Level\n\nBonus\n\n1\n\n+2\n\n5\n\n+3").split("\n")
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
        val lines = ("While holding the staff, you can cast one of\nthe spells on the following table from it, using your\n" +
            "spell save DC. The table indicates how many charges\nyou must expend to cast the spell.\nSpell\n\nCost\n\nKnock\n\n2\n\nLight\n\n0\n\n" +
            "Spell\n\nCost\n\nWeb\n\n2").split("\n")
        val expected = listOf("| Spell | Cost |\n|---|---|\n| Knock | 2 |\n| Light | 0 |\n| Web | 2 |")

        // When
        val actual = tableRunsIn(lines, null).map { tableBlocks(lines.slice(it)) }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action whose name ends in its use starts its own paragraph after the damage line before it`() {
        // Given
        val lines = listOf("Bite. Melee Attack Roll: +5, reach 5 ft. Hit: 10 (2d6 + 3) Slashing damage plus 3 (1d6) Acid damage.",
            "Acid Spray (Recharge 5–6). Dexterity Saving Throw: DC 12, each creature in a Line.")
        val expected = listOf("***Bite.*** Melee Attack Roll: +5, reach 5 ft. Hit: 10 (2d6 + 3) Slashing damage plus 3 (1d6) Acid damage.",
            "***Acid Spray (Recharge 5–6).*** Dexterity Saving Throw: DC 12, each creature in a Line.")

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
        val lines = listOf("Casting Time: Reaction, which you take when you see a", "creature casting a spell with",
            "Verbal, Somatic, or Material components", "Range: 60 feet", "Component: S", "Duration: Instantaneous", "",
            "You attempt to interrupt a creature.")
        val expected = listOf("**Casting Time:** Reaction, which you take when you see a creature casting a spell with Verbal, Somatic, or Material components",
            "**Range:** 60 feet", "**Component:** S", "**Duration:** Instantaneous", "You attempt to interrupt a creature.")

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
        val lines = ("Primary Ability\n\nStrength\n\nHit Point Die\n\nD12 per level\n\nStarting Equipment\n\n" +
            "Choose A or B: (A) Greataxe,\n4 Handaxes, Explorer’s Pack,\nand 15 GP; or (B) 75 GP").split("\n")
        val expected = listOf(lines.indices)

        // When
        val actual = tableRunsIn(lines, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading and the sentence under it after a table are left out of it`() {
        // Given
        val lines = ("Levels\n\nDamage\n\n5–10\n\n10 (3d6)\n\n11–16\n\n21 (6d6)\n\n" +
            "Combat Encounters\nThe following features can make a combat encounter more interesting:").split("\n")
        val expected = listOf(0..10)

        // When
        val actual = tableRunsIn(lines, null)

        // Then
        assertEquals(expected, actual)
    }
}
