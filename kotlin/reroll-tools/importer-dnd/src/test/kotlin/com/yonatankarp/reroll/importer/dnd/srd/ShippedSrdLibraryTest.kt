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
    fun `each example trap is a section of its own, headed by its name over its kind`() {
        // Given
        val traps = listOf("Collapsing Roof", "Falling Net", "Fire-Casting Statue", "Hidden Pit", "Poisoned Needle", "Rolling Stone")
        val expected = traps.map { true }

        // When
        val actual = traps.map { trap ->
            library.entries.singleOrNull { it.path == listOf("Gameplay Toolbox", trap) }
                ?.let { TRAP_SECTION.containsMatchIn(library.files.getValue(it.file)) && library.files.getValue(it.file).startsWith("### $trap\n") } == true
        }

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

// A trap's kind line in italics under its heading.
private val TRAP_SECTION = Regex("""^### [^\n]+\n\n\*(?:Deadly|Nuisance) Trap \(Levels""")

// The sections whose tables pdftotext scrambled past what the converter can read back without the PDF's layout: cells
// cut off at a column's edge, or two tables' cells set in turn.
private val SCRAMBLED_PAST_READING = listOf(
    // The ability table's cells cut off at its column's edge ("n normal", "lie, or wear").
    "Playing the Game › Saving Throw Proficiencies",
    // The elf lineages' table: its cells cut off at the column's edge and printed after it.
    "Character Origins › Wood Elf",
    // The weapons table's Mastery and Properties cells cut off and set among the next rows.
    "Equipment › Vex",
    // The gear table's cells around Ammunition, which has no weight or cost of its own, set out of order down the page.
    "Equipment › Adventuring Gear",
    // The airborne and waterborne vehicles' table set in turn with the lifestyle table, its header cut.
    "Equipment › Lifestyle Expenses",
    // The travel terrain and encounter distance tables set in turn, "Encounter Distan" cut.
    "Gameplay Toolbox › Special Movement",
    // The levers' Down column cut off, its first cells at the column's edge ("sw", "atta").
    "Magic Items › Apparatus of the Crab",
)
