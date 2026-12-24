package com.yonatankarp.reroll.importer.rulings

import kotlin.test.Test
import kotlin.test.assertEquals

// What a ruling rules on, over the invented headings of a compendium of questions and errata.
class SubjectsOfTest {
    private fun ruledOn(case: String): List<String> =
        RulingCases.place(case).let { subjectsOf(RulingCases.verdicts, it.at, "new", RulingCases.index, RulingCases::bookOf, it.glossary) }

    @Test
    fun `a question rules on the names it prints, not on a feature its section shares a name with`() {
        // Given
        val cases = listOf("a question's section and its names", "a question beside a question")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a question rules on its class's section, once where it names the class too`() {
        // Given
        val cases = listOf("a question in a class's section", "a question in a class's section naming the class")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a question rules on the feat its section is about, a sibling question passed over`() {
        // Given
        val cases = listOf("a question in a feat's section", "a question below a question in a feat's section", "a question in no linked section")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum rules on its entry in the book its top heading names`() {
        // Given
        val cases = listOf("an erratum's entry")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum of a book the library lacks rules on nothing`() {
        // Given
        val cases = listOf("an erratum of a book the library lacks")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum whose name is a rules term rules on the term alone`() {
        // Given
        val cases = listOf("an erratum whose name is a term", "a term's erratum", "a plural term's erratum")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum drops its page and its glossary label`() {
        // Given
        val cases = listOf("a labelled term's erratum", "a labelled term's erratum with the glossary's kinds")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `other lore is an erratum's entry where nothing else has its name, and only by that name`() {
        // Given
        val cases = listOf("other lore's erratum", "other lore's erratum outside the glossary's kinds", "other lore's erratum by another name", "an erratum of a spell and other lore of one name")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum finds no feature by its last word, no ruling and no other book's entry`() {
        // Given
        val cases = listOf("an erratum naming only a feature's last word", "an erratum naming a ruling", "an erratum naming another book's entry")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a place with no heading is no ruling`() {
        // Given
        val cases = listOf("no ruling there", "past the last heading")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }
}
