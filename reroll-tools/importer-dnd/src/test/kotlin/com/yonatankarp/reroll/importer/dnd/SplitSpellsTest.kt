package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's spell text cut into its spells, each with the facts its header and fields give.
class SplitSpellsTest {
    private val texts = SpellTexts("entries")

    @Test
    fun `a cantrip and a levelled spell give their level school classes fields and description`() {
        // Given
        val names = listOf("a cantrip", "a levelled spell", "a name with punctuation", "words after the classes", "no classes and stray commas")
        val expected = texts.expectedFor(names)

        // When
        val actual = texts.readAll(names, ::splitValues)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `classes run on until the bracket closes and a header that never closes it leaves no fields`() {
        // Given
        val names = listOf("classes wrapping onto later lines", "classes never closed", "a note after the classes")
        val expected = texts.expectedFor(names)

        // When
        val actual = texts.readAll(names, ::splitValues)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a field's value runs on to the next field but the duration's does not`() {
        // Given
        val names = listOf(
            "a singular component label",
            "a field wrapping onto the next line",
            "a field with its value on the next line",
            "range and components on their next lines",
            "lines after the duration are the description",
            "a field again after its value",
            "a field after the description begins",
            "a field line broken by a line separator",
            "a no-break space or a tab after a field label",
        )
        val expected = texts.expectedFor(names)

        // When
        val actual = texts.readAll(names, ::splitValues)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missing field or a duration the rules cannot hold is the spell's problem`() {
        // Given
        val names = listOf("a missing field", "a duration the rules cannot hold")
        val expected = texts.expectedFor(names)

        // When
        val actual = texts.readAll(names, ::splitValues)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a single round lasts to the end of the next turn only where the spell keeps it open until then`() {
        // Given
        val names = listOf(
            "a round kept to the end of the next turn",
            "the next turn's end in capitals",
            "a round with an end before the next turn's end",
            "a longer spell whose text names the next turn's end",
        )
        val expected = texts.expectedFor(names)

        // When
        val actual = texts.readAll(names, ::splitValues)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a duration line naming the next turn's start or end lasts to it`() {
        // Given
        val names = listOf("a line lasting until the end of the next turn", "a line lasting until the start of the next turn")
        val expected = texts.expectedFor(names)

        // When
        val actual = texts.readAll(names, ::splitValues)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a casting time naming a ritual makes the spell one`() {
        // Given
        val names = listOf("a ritual", "ritual inside a word")
        val expected = texts.expectedFor(names)

        // When
        val actual = texts.readAll(names, ::splitValues)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells are cut at each header and named by the line before it`() {
        // Given
        val names = listOf("several spells in a row", "two headers in a row", "a header on the first line", "lines that are no header", "a line separator inside the classes", "no spells")
        val expected = texts.expectedFor(names)

        // When
        val actual = texts.readAll(names, ::splitValues)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `footers blank lines and the spaces around lines are passed over`() {
        // Given
        val names = listOf("page footers blank lines and spaces", "no-break spaces around the name")
        val expected = texts.expectedFor(names)

        // When
        val actual = texts.readAll(names, ::splitValues)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page's extracted spell text is cut into its spells`() {
        // Given
        val pages = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/pages")
        val expected = pages.resolve("cinder-grimoire.split.json").readText()

        // When
        val actual = jsonText(splitValues(pages.resolve("cinder-grimoire.spells.txt").readText())) + "\n"

        // Then
        assertEquals(expected, actual)
    }
}
