package com.yonatankarp.reroll.importer.rulings

import kotlin.test.Test
import kotlin.test.assertEquals

// The index of rulings beside the sections they rule on, written as each ruling book's rulings.json.
class RulingIndexTest {
    @Test
    fun `a ruling is listed beside each section that describes what it rules on`() {
        // Given
        val shelf = RulingCases.shelf("a ruling beside the section of what it rules on")
        val expected = RulingCases.files("a ruling beside the section of what it rules on")

        // When
        val actual = RulingCases.written(rulingIndex(shelf.rulings, shelf.verdicts, shelf.same))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section linked to a copy lists nothing when no copies are given`() {
        // Given
        val shelf = RulingCases.shelf("a section linked to a copy, with no copies given")
        val expected = RulingCases.files("a section linked to a copy, with no copies given")

        // When
        val actual = RulingCases.written(rulingIndex(shelf.rulings, shelf.verdicts, shelf.same))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section linked to a copy of what a ruling rules on lists it`() {
        // Given
        val shelf = RulingCases.shelf("a section linked to a copy")
        val expected = RulingCases.files("a section linked to a copy")

        // When
        val actual = RulingCases.written(rulingIndex(shelf.rulings, shelf.verdicts, shelf.same))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rulings are listed in reading order, each section once, sections in order, never beside a ruling book's own`() {
        // Given
        val shelf = RulingCases.shelf("rulings in reading order and sections in order")
        val expected = RulingCases.files("rulings in reading order and sections in order")

        // When
        val actual = RulingCases.written(rulingIndex(shelf.rulings, shelf.verdicts, shelf.same))

        // Then
        assertEquals(expected, actual)
    }
}
