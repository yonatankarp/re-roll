package com.yonatankarp.reroll.importer.dnd.srd

import com.yonatankarp.reroll.importer.library.LibraryEntry
import com.yonatankarp.reroll.importer.library.LibraryKind
import kotlin.test.Test
import kotlin.test.assertEquals

// The check for a library read badly from a book's pages: each shape it looks for is found where a section has it.
class LibraryShapesTest {
    @Test
    fun `a table set as paragraphs of a few words is found`() {
        // Given
        val text = "### Coins\n\nCoin\n\nValue\n\nCopper\n\n1 CP\n"
        val expected = setOf(LibraryShape.TableAsWords)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paragraph cut off from the one it goes on from is found`() {
        // Given
        val text = "### Resting\n\nA Short Rest lasts at least\n\nan hour, as the rules say.\n"
        val expected = setOf(LibraryShape.CutParagraph)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run-in heading left unmarked is found`() {
        // Given
        val text = "### Cover\n\nHalf Cover. A target has half cover if an obstacle blocks at least half of it.\n"
        val expected = setOf(LibraryShape.UnmarkedRunIn)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster's abilities read across the columns are found`() {
        // Given
        val text = "### Wolf\n\n*Medium Beast, Unaligned*\n\nStr 12 +1 +1 Int 3 −4 −4\n\nDex 15 +2 +2 Wis 12 +1 +1\n"
        val expected = setOf(LibraryShape.AbilitiesInterleaved)

        // When
        val actual = shapesOf(text, LibraryKind.Monster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table of abilities out of their order is found`() {
        // Given
        val rows = listOf("Str", "Int", "Dex", "Wis", "Con", "Cha").joinToString("\n") { "| $it | 10 | +0 | +0 |" }
        val text = "### Wolf\n\n$ABILITY_HEADER\n|---|---|---|---|\n$rows\n"
        val expected = setOf(LibraryShape.AbilitiesInterleaved)

        // When
        val actual = shapesOf(text, LibraryKind.Monster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a path two sections have is found`() {
        // Given
        val entries = listOf(
            LibraryEntry(listOf("Classes", "Level 1: Spellcasting"), "", "0001-a.md", 10, LibraryKind.Rules),
            LibraryEntry(listOf("Classes", "Level 1: Spellcasting"), "", "0002-b.md", 10, LibraryKind.Rules),
            LibraryEntry(listOf("Classes", "Bard", "Level 1: Spellcasting"), "", "0003-c.md", 10, LibraryKind.Rules),
        )
        val expected = listOf(listOf("Classes", "Level 1: Spellcasting"))

        // When
        val actual = repeatedPaths(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section read well has no shape`() {
        // Given
        val rows = ABILITIES.joinToString("\n") { "| $it | 10 | +0 | +0 |" }
        val text = "### Wolf\n\n*Medium Beast, Unaligned*\n\n***Pack Tactics.*** The wolf has Advantage.\n\n" +
            "***Bite.*** Hit: 7 (2d4 + 2) Piercing damage plus 3 (1d6) Cold damage.\n\n***Cold Breath (Recharge 5–6).*** Failure: 10 (3d6)" +
            " Cold damage.\n\n- A pack's howl\n\n" +
            "| Coin | Value |\n|---|---|\n| Copper | 1 CP |\n\n$ABILITY_HEADER\n|---|---|---|---|\n$rows\n"
        val expected = emptySet<LibraryShape>()

        // When
        val actual = shapesOf(text, LibraryKind.Monster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action run on into the damage line before it is found`() {
        // Given
        val text = "### Ankheg\n\n***Bite.*** Hit: 10 (2d6 + 3) Slashing damage. Acid Spray (Recharge 6). Dexterity Saving Throw: DC 12.\n"
        val expected = setOf(LibraryShape.GluedAction)

        // When
        val actual = shapesOf(text, LibraryKind.Monster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage roll cut from its damage type is found`() {
        // Given
        val text = "### Dragon\n\n***Thunderclap.*** Failure: 10 (3d6)\n\nThunder damage, and the target is Deafened.\n"
        val expected = setOf(LibraryShape.SplitDamage)

        // When
        val actual = shapesOf(text, LibraryKind.Monster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item run into another section is found`() {
        // Given
        val text = "### Dagger of Venom\n\nIt hums. Dancing Sword Weapon (Greatsword or Longsword), Very Rare (Requires Attunement) You toss it.\n"
        val expected = setOf(LibraryShape.SwallowedEntry)

        // When
        val actual = shapesOf(text, LibraryKind.Item)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's labelled line cut in two is found`() {
        // Given
        val text = "### Counterspell\n\n**Casting Time:** Reaction, which you take when you see a spell with\n\n" +
            "Verbal, Somatic, or Material components\n\n**Range:** 60 feet\n"
        val expected = setOf(LibraryShape.CutSpellLine)

        // When
        val actual = shapesOf(text, LibraryKind.Spell)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's label left unmarked is found`() {
        // Given
        val text = "### Barkskin\n\n**Range:** Touch\n\nComponent: V, S, M (a handful of bark)\n\nYou touch a willing creature.\n"
        val expected = setOf(LibraryShape.CutSpellLine)

        // When
        val actual = shapesOf(text, LibraryKind.Spell)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a list's item with no words is found`() {
        // Given
        val text = "### Long Rest\n\nIt is stopped by these:\n\n- \n\n- Taking any damage\n"
        val expected = setOf(LibraryShape.EmptyListItem)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row of rolls set as a paragraph is found`() {
        // Given
        val text = "### Bag of Beans\n\n| 1d100 | Effect |\n|---|---|\n| 01 | Toadstools sprout. |\n\n02–10 A geyser erupts.\n"
        val expected = setOf(LibraryShape.RollAsProse)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table of rolls of one column is found`() {
        // Given
        val text = "### Bag of Beans\n\n| 61–70 |\n|---|\n| A hungry Bulette burrows up and attacks. |\n| 71–80 |\n"
        val expected = setOf(LibraryShape.RollAsProse)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table whose last row is left short is found`() {
        // Given
        val text = "### Choose Languages\n\n| 1d12 | Language |\n|---|---|\n| 1 | Common Sign Language |\n| 2 | Draconic |\n| 10–11 Halfling 12 |  |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `column labels run into one cell are found`() {
        // Given
        val text = "### Assign Ability Scores\n\n| Class | Str. | Dex. Con. Int. |\n|---|---|---|\n| Barbarian | 15 | 13 |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty header cell is found`() {
        // Given
        val text = "### Bard\n\n| Level | Proficiency Bonus |  |\n|---|---|---|\n| 1 | +2 | Spellcasting |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a header cell cut at its start is found`() {
        // Given
        val text = "### Wizard\n\n| Level | antrips | Prepared Spells |\n|---|---|---|\n| 1 | 3 | 4 |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `column labels run together are found`() {
        // Given
        val text = "### Sorcerer\n\n| Proficiency Level Bonus | Features | Points |\n|---|---|---|\n| 1 +2 | Spellcasting | — |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a label run on into a row's cell is found`() {
        // Given
        val text = "### Ranger\n\n| Level | Bonus | Features |\n|---|---|---|\n| 15 | +5 | Subclass feature |\n| 16 | +5 | Ability Score Improvement Class Features |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a header cell holding a row's values is found`() {
        // Given
        val text = "### Cantrips\n\n| Spell Level | Time | Cost Cantrip 1 day 15 GP |\n|---|---|---|\n| 1 | 1 day | 25 GP |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a header cell holding a sentence is found`() {
        // Given
        val text = "### Poisons\n\n| Injury Poison | A creature subjected to this poison makes a saving throw and takes damage on a failed one. |\n|---|---|\n| Torpor | Ingested |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a header said again in a row is found`() {
        // Given
        val text = "### Experience Points\n\n| CR | XP | Kind |\n|---|---|---|\n| 0 | 10 | Beast |\n| CR | XP | 1 |\n| 1 | 200 | Beast |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one column of numbers under a label is found`() {
        // Given
        val text = "### Multiclassing\n\n| Spell Slots per Spell Level Level |\n|---|\n| 1 |\n| 2 |\n| 3 |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class's features table set as a paragraph is found`() {
        // Given
        val text = "### Druid\n\nDruid Features Level Proficiency Bonus Class Features 1 +2 Spellcasting 2 +2 Wild Shape 3 +2 Druid Subclass 4 +2 Ability Score Improvement 5 +3 Wild Resurgence\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole table with a group row and values in its cells is not found`() {
        // Given
        val text = "### Saddles\n\n| Item | Weight | Cost |\n|---|---|---|\n| Cart | 200 lb. | 15 GP |\n| Saddle |  |  |\n| Exotic | 40 lb. | 60 GP |\n| 1d4 | 2 lb. | 1 GP |\n"
        val expected = emptySet<LibraryShape>()

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a header cell a label ran on into is found`() {
        // Given
        val text = "### Barbarian\n\n| Level | Rages Class Features |\n|---|---|\n| 1 | 2 |\n| 2 | 2 |\n"
        val expected = setOf(LibraryShape.ScrambledTable)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trap's trigger left plain is found`() {
        // Given
        val text = "### Spiked Pit\n\n*Deadly Trap (Levels 1–4)*\n\nTrigger: A creature moves onto the pit’s lid\n\n**Duration:** Instantaneous\n"
        val expected = setOf(LibraryShape.CutSpellLine)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }
}
