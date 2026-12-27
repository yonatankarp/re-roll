package com.yonatankarp.reroll.importer.rulings

import kotlin.test.Test
import kotlin.test.assertEquals

// What a ruling's question names, over the invented entities of the rulings cases.
class MentionsTest {
    private fun mentioned(case: String): List<String> = RulingCases.question(case).let { mentions(RulingCases.index, it.text, it.edition, it.glossary) }

    @Test
    fun `a run of capitalized words names an entity of the question's edition`() {
        // Given
        val cases = listOf("capitalized names")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lower-case words name an entity only as its whole name`() {
        // Given
        val cases = listOf("lower-case names in the old edition", "lower-case words starting with a joiner", "lower-case words ending in a joiner", "lower-case words in the plural", "a capitalized run ending in a joiner")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the word after a name picks its kind`() {
        // Given
        val cases = listOf("the word after a name picks its kind", "a feat and a background", "an item before weapon", "a name before trait")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name of two kinds names both`() {
        // Given
        val cases = listOf("a name of two kinds", "a digit starts a name", "a plus starts a name")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules term's name names no spell unless the next word says so`() {
        // Given
        val cases = listOf("a term's name names no spell", "a term's name before a kind word")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a glossary entity's name names the term in its own edition only`() {
        // Given
        val cases = listOf("a glossary entity's name", "a glossary entity's name before spell", "a glossary name of another edition")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sentence's first word alone names nothing`() {
        // Given
        val cases = listOf("a sentence's first word", "a first clause that is empty")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `Bastion orders, tables and rulings are no subjects`() {
        // Given
        val cases = listOf("a Bastion order and a one-word lower-case name", "a table and a ruling are no subjects")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a possessive ends a name, and one word before a possessive names nothing alone`() {
        // Given
        val cases = listOf("a possessive ends a name", "a possessive inside a run", "a possessive before a capitalized word")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one word that starts a longer capitalized name is that name's`() {
        // Given
        val cases = listOf("a capitalized word before a capitalized word", "a plural capitalized name")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lower-case spell is named only after a word that introduces one`() {
        // Given
        val cases = listOf("a spell after a cue", "a spell with no cue", "a short word after a cue", "a spell after for", "a spell named by a cue in capitals", "a spell after a cue with lower-case kinds")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster family is lore but no rules term`() {
        // Given
        val cases = listOf("a family is no term")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one lower-case word names only a kind the glossary says books print that way`() {
        // Given
        val cases = listOf("a lower-case condition", "a lower-case condition with no glossary")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lower-case words name a rules term in either number, other lore only by its capitalized name`() {
        // Given
        val cases = listOf("a lower-case term in either number", "lower-case lore that is no term", "a capitalized name of other lore", "other lore with of in its name", "a lower-case term with a joiner edge", "a lower-case term by every lore kind")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules term of the glossary's kinds before a kind word naming nothing of that name is the term`() {
        // Given
        val cases = listOf("a term before a kind word naming nothing", "a weapon property before weapon", "a spell before weapon", "a property outside the glossary's kinds before weapon")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one lower-case word of another kind names a rules term the glossary lists`() {
        // Given
        val cases = listOf("a lower-case term word not listed", "a lower-case term word listed", "a listed lower-case word of no term")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name names the thing itself over each of its variants`() {
        // Given
        val cases = listOf("the thing itself over its variants", "variants where the thing itself is missing")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a capitalized name runs over its joiners up to six words`() {
        // Given
        val cases = listOf("a name with joiners inside", "a long run", "a six-word name")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any space a book prints parts words and an empty question names nothing`() {
        // Given
        val cases = listOf("a no-break space between words", "an empty question")
        val expected = cases.map(RulingCases::mentioned)

        // When
        val actual = cases.map(::mentioned)

        // Then
        assertEquals(expected, actual)
    }

    // The old finder threw on a word after a name that is an object's built-in member: such a word names no kind, so
    // the name reads as it does with no word after it.
    @Test
    fun `a word after a name that names no kind leaves the name as it is`() {
        // Given
        val questions = listOf("Is a Hush constructor loud?", "Is a Hush __proto__ loud?")
        val expected = questions.map { RulingCases.mentioned("a name of two kinds") }

        // When
        val actual = questions.map { mentions(RulingCases.index, it, "new") }

        // Then
        assertEquals(expected, actual)
    }

    // The old finder cached an edition's term names under one key for no kinds and an empty set of kinds, so the
    // second read the first's names; each read here is its own.
    @Test
    fun `an empty set of kinds reads no rules terms after a read with every lore kind`() {
        // Given
        val question = RulingCases.question("a term's name with an empty set of kinds")
        val expected = RulingCases.mentioned("a term's name with an empty set of kinds")
        mentions(RulingCases.index, question.text, question.edition)

        // When
        val actual = mentions(RulingCases.index, question.text, question.edition, question.glossary)

        // Then
        assertEquals(expected, actual)
    }

    // A weapon property's name is the property and its own book's rules term, not another book's term of that name; a
    // capitalized name before lower-case words is that name alone, though a clause's first word and a name's inner
    // lower-case words are no such thing.
    @Test
    fun `a name's own words and its book pin down what it names`() {
        // Given
        val cases = mapOf(
            "Can a Sharp weapon cut twice, as the Sharp property says?" to listOf("hb:weapon-property/sharp", "hb:rule-term/sharp"),
            "Can Spellwork options be mixed?" to listOf("hb:feature/warden-spellwork"),
            "Does One with Dusk end?" to listOf("hb:feature/warden-one-with-dusk"),
            "Is it loud? Ring of quiet too?" to listOf("hb:item/ring-of-quiet"),
        )
        val expected = cases.values.toList()

        // When
        val actual = cases.keys.map { mentions(RulingCases.index, it, "new") }

        // Then
        assertEquals(expected, actual)
    }
}
