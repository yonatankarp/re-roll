package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import kotlin.test.Test
import kotlin.test.assertEquals

// Life Domain Spells: from Cleric level 3 the Life cleric always has Bless and Cure Wounds prepared, after the spells
// it answered and each once. The cleric pregen at level 3 knowing Sacred Flame and the levelled spells the test names.

class LifeDomainSpellsTest {
    @Test
    fun `a life cleric knowing only guiding bolt has bless and cure wounds prepared after it`() {
        // Given
        val build = clericPregen(3, levelled = listOf(GUIDING_BOLT), domain = LIFE_DOMAIN).built()
        val expected = listOf(SACRED_FLAME, GUIDING_BOLT, BLESS, CURE_WOUNDS).map { it.id }

        // When
        val actual = build.spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric of no domain has only what it answered`() {
        // Given
        val build = clericPregen(3, levelled = listOf(GUIDING_BOLT)).built()
        val expected = listOf(SACRED_FLAME, GUIDING_BOLT).map { it.id }

        // When
        val actual = build.spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a life cleric that answered bless and cure wounds has each once, where it answered them`() {
        // Given: the pregen's Bless, Cure Wounds, Healing Word and Guiding Bolt
        val build = clericPregen(3, domain = LIFE_DOMAIN).built()
        val expected = listOf(SACRED_FLAME, BLESS, CURE_WOUNDS, HEALING_WORD, GUIDING_BOLT).map { it.id }

        // When
        val actual = build.spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 2 the domain is not yet chosen`() {
        // Given
        val build = clericPregen(2, levelled = listOf(GUIDING_BOLT), domain = LIFE_DOMAIN).built()
        val expected = listOf(SACRED_FLAME, GUIDING_BOLT).map { it.id }

        // When
        val actual = build.spells.map { it.id }

        // Then
        assertEquals(expected, actual)
    }
}
