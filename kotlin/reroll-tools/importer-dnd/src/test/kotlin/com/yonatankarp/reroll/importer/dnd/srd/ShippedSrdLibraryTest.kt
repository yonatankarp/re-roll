package com.yonatankarp.reroll.importer.dnd.srd

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped SRD library: what the converter makes of the SRD's text, read well.
class ShippedSrdLibraryTest {
    private val repository = File(System.getProperty("reroll.repository"))
    private val library = srdLibrary { repository.resolve("sources/srd52/text").resolve(it).readText() }

    @Test
    fun `the shipped library is what the converter makes of the srd's text`() {
        // Given
        val shipped = repository.resolve("plugins/rules/srd52/library")
        val expected = shipped.listFiles().orEmpty().filter { it.extension == "md" }.associate { it.name to it.readText() }

        // When
        val actual = library.files

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no section of the shipped library takes a shape of text read badly`() {
        // Given
        val expected = emptyMap<String, Set<LibraryShape>>()

        // When
        val actual = library.entries.associate { it.file to shapesOf(library.files.getValue(it.file), it.kind) - LibraryShape.ScrambledTable }
            .filterValues { it.isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the only scrambled tables left are those the text's extract scrambled past reading`() {
        // Given
        val expected = SCRAMBLED_PAST_READING

        // When
        val actual = library.entries.filter { LibraryShape.ScrambledTable in shapesOf(library.files.getValue(it.file), it.kind) }
            .map { it.path.joinToString(" › ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no two sections of the shipped library have one path`() {
        // Given
        val expected = emptyList<List<String>>()

        // When
        val actual = repeatedPaths(library.entries)

        // Then
        assertEquals(expected, actual)
    }
}

// The sections whose tables pdftotext scrambled past what the converter can read back without the PDF's layout: cells
// cut off at a column's edge and printed elsewhere, headers in the wrong order, rows set before their header.
private val SCRAMBLED_PAST_READING = listOf(
    "Playing the Game › Saving Throw Proficiencies",
    "Playing the Game › Search",
    "Playing the Game › Travel Pace",
    "Playing the Game › Cover",
    "Character Creation › Choose Languages",
    "Classes › Cleric › Cleric Spell List",
    "Classes › Paladin › Level 1: Lay On Hands",
    "Classes › Paladin › Paladin Spell List",
    "Classes › Ranger › Level 1: Spellcasting",
    "Classes › Ranger › Ranger Spell List",
    "Character Origins › Wood Elf",
    "Equipment › Vex",
    "Equipment › Adventuring Gear",
    "Equipment › Lifestyle Expenses",
    "Spells › School of Magic",
    "Spells › Creation",
    "Spells › Prismatic Spray",
    "Spells › Scrying",
    "Rules Glossary › Glossary Conventions",
    "Rules Glossary › Dehydration [Hazard]",
    "Rules Glossary › Influence [Action]",
    "Gameplay Toolbox › Special Movement",
    "Gameplay Toolbox › Parts of a Trap",
    "Gameplay Toolbox › Fire-Casting Statue",
    "Magic Items › Tools",
    "Magic Items › Manual of Golems",
    "Magic Items › Mysterious Deck",
    "Magic Items › Potions of Healing",
    "Magic Items › Staff of the Magi",
    "Monsters › Experience Points",
)
