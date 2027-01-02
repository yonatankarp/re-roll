package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.rulebook.goblinAmbushRulebook
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature only a subclass grants, the Life Domain's Preserve Life at Cleric 3, is found among those a character can
// hold, by the rules and by the id a save names it by.

private val PRESERVE_LIFE = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/preserve-life")))

class PickedSubclassFeatureTest {
    @Test
    fun `the rules find a feature a subclass grants`() {
        // Given
        val expected = PRESERVE_LIFE

        // When
        val actual = goblinAmbushRulebook.feature(PRESERVE_LIFE)?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save's feature a subclass grants is found by its id`() {
        // Given
        val expected = PRESERVE_LIFE

        // When
        val actual = Picked(goblinAmbushRulebook).feature(PRESERVE_LIFE.toString())?.id

        // Then
        assertEquals(expected, actual)
    }
}
