package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.THAUMATURGY
import kotlin.test.Test
import kotlin.test.assertEquals

// The spells of a feature's own list a pick offers, as the Magician's: those not learned yet, those that act first.
class SpellsFromOfferTest {
    private val magicianCantrip =
        CharacterClass.Choice.SpellsFrom("variant:srd52:feature/primal-order:magician-cantrip", 1, listOf(MAGE_HAND, THAUMATURGY, RAY_OF_FROST))

    private fun offeredKnowing(vararg known: ListedSpell): List<Pick> {
        val answers = known.map { CharacterBuild.Answer.Spells(listOf(it)) }
        return buildOf(levels = listOf(level(WARLOCK, *answers.toTypedArray()))).built()
            .offered(magicianCantrip, WARLOCK, Level.of(1), emptyMap())
    }

    @Test
    fun `the spells that act are offered before those that only tell`() {
        // Given
        val expected = listOf(THAUMATURGY, RAY_OF_FROST, MAGE_HAND).map(Pick::LearnedSpell)

        // When
        val actual = offeredKnowing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell already learned is not offered again`() {
        // Given
        val expected = listOf(THAUMATURGY, MAGE_HAND).map(Pick::LearnedSpell)

        // When
        val actual = offeredKnowing(RAY_OF_FROST)

        // Then
        assertEquals(expected, actual)
    }
}
