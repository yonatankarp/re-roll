package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals

class FeatAbilityIncreaseTest {
    @Test
    fun `a feat offering two abilities raises only those two`() {
        // Given
        val page = aGeneralFeatPage("Lantern Warden", "Increase your Wisdom or Charisma score by 1, to a maximum of 20.")
        val expected = Drafted(listOf("wis", "cha"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat listing three abilities after its increase raises only those three`() {
        // Given
        val page = aGeneralFeatPage("Quill Savant", "Increase one ability score by 1, to a maximum of 20: Intelligence, Wisdom, or Charisma.")
        val expected = Drafted(listOf("int", "wis", "cha"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat raising any one ability raises any of the six`() {
        // Given
        val page = aGeneralFeatPage("Wandering Star", "Increase any one ability score by 1, to a maximum of 20.")
        val expected = Drafted(listOf("str", "dex", "con", "int", "wis", "cha"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat raising one ability of your choice raises any of the six`() {
        // Given
        val page = aGeneralFeatPage("Open Road", "Increase one ability score of your choice by 1, to a maximum of 20.")
        val expected = Drafted(listOf("str", "dex", "con", "int", "wis", "cha"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat raising one ability you lack saving throw proficiency in raises any of the six`() {
        // Given
        val page = aGeneralFeatPage("Stubborn Root", "Increase one ability score in which you lack saving throw proficiency by 1.")
        val expected = Drafted(listOf("str", "dex", "con", "int", "wis", "cha"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat raising one fixed ability raises only that one`() {
        // Given
        val page = aGeneralFeatPage("Iron Lungs", "Increase your Constitution score by 1, to a maximum of 20.")
        val expected = Drafted(listOf("con"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sentence after the increase names no ability it raises`() {
        // Given
        val page = aGeneralFeatPage("Brine Diver", "Increase your Dexterity score by 1. You hold your breath as long as your Constitution allows.")
        val expected = Drafted(listOf("dex"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase that names no ability and offers none is told and raises nothing`() {
        // Given
        val page = aGeneralFeatPage("Echo Binder", "Increase the score your bound echo favours by 1, to a maximum of 20.")
        val expected = Drafted(null, listOf("ability score increase names no ability it can be read as"))

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase saying any but offering no ability is told and raises nothing`() {
        // Given
        val page = aGeneralFeatPage("Tide Caller", "Increase the score of any tide you call by 1, to a maximum of 20.")
        val expected = Drafted(null, listOf("ability score increase names no ability it can be read as"))

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat with no increase raises nothing and tells nothing`() {
        // Given
        val page = aGeneralFeatPage("Quiet Step", null)
        val expected = Drafted(null, emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a racial feat raising a score in a line of its benefits raises the abilities it lists`() {
        // Given
        val page = aRacialFeatPage("<p>You gain these invented benefits:</p>\n<ul><li>Increase your Dexterity, Wisdom, or Charisma score by 1, to a maximum of 20.</li>\n<li>You hum an invented tune.</li></ul>\n")
        val expected = Drafted(listOf("dex", "wis", "cha"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a racial feat raising a score in a paragraph of its own raises that one`() {
        // Given
        val page = aRacialFeatPage("<p>Increase your Constitution score by 1, to a maximum of 20.</p>\n<p>You shrug off an invented chill.</p>\n")
        val expected = Drafted(listOf("con"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a racial feat's plain increase naming no ability is told and raises nothing`() {
        // Given
        val page = aRacialFeatPage("<ul><li>Increase the score your kin favours by 1, to a maximum of 20.</li></ul>\n")
        val expected = Drafted(null, listOf("ability score increase names no ability it can be read as"))

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase told inside a sentence or a paragraph or of no score raises nothing`() {
        // Given
        val page = aRacialFeatPage(
            "<p>When the moon rises you may increase your Strength score by 1 until dawn.</p>\n" +
                "<p>You hum at dusk. Increase your Wisdom score by 1 while you hum.</p>\n" +
                "<ul><li>Increase your walking speed by 1 foot.</li></ul>\n",
        )
        val expected = Drafted(null, emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain increase of a score by more than 1 raises nothing`() {
        // Given
        val page = aRacialFeatPage("<ul><li>Increase your Strength score by 2, to a maximum of 20.</li></ul>\n")
        val expected = Drafted(null, emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain increase offering 2 to one score or 1 to two raises nothing`() {
        // Given
        val page = aRacialFeatPage("<p>Increase one ability score of your choice by 2, or increase two ability scores of your choice by 1.</p>\n")
        val expected = Drafted(null, emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ability score increase heading wins over a plain increase line`() {
        // Given
        val page = aGeneralFeatPage("Twin Tide", "Increase your Wisdom score by 1.") +
            "<p>Increase your Strength score by 1 while you swim.</p>\n"
        val expected = Drafted(listOf("wis"), emptyList())

        // When
        val actual = draftedFeat(page)

        // Then
        assertEquals(expected, actual)
    }

    /** What a feat's draft holds of its increase: the abilities it raises, null where none, and what is told of it. */
    private data class Drafted(val abilityIncrease: List<String>?, val notes: List<String>)

    // A page printing one invented general feat, with an Ability Score Increase saying what [increase] says.
    private fun aGeneralFeatPage(name: String, increase: String?): String =
        "<h3 id=\"feat\">$name</h3>\n<p><em>General Feat (Prerequisite: Level 4+)</em></p>\n" +
            (increase?.let { "<p><strong><em>Ability Score Increase.</em></strong> $it</p>\n" } ?: "") +
            "<p><strong><em>Knack.</em></strong> You do a small invented thing.</p>\n"

    // A 2014 chapter of racial feats printing one invented feat, whose text is [body].
    private fun aRacialFeatPage(body: String): String =
        "<h1 id=\"racial\">Invented Racial Feats</h1>\n<h2 id=\"kin\">By Kin</h2>\n<h3 id=\"feat\">Moth Kin</h3>\n" +
            "<p><em>Prerequisite: Moth kin</em></p>\n$body"

    private fun draftedFeat(page: String): Drafted {
        val feat = parseFeatsFromHtml(page, "invented-feats").single()
        val increase = (feat.entry as? Value.Mapping)?.get("abilityIncrease") as? Value.Sequence
        return Drafted(increase?.items?.map { (it as? Value.Text)?.text.orEmpty() }, feat.notes)
    }
}
