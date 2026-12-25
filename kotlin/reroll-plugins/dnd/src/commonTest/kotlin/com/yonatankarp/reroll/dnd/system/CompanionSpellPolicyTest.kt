package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.MAGICIAN_CANTRIP
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.THAUMATURGY
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion learns among the spells that act, those the rules cast and those they don't alike, over those that only
// tell: offered Light, Mage Hand and Ray of Frost, the second face of its draw is Ray of Frost.
class CompanionSpellPolicyTest {
    private val offered = listOf(THAUMATURGY, MAGE_HAND, RAY_OF_FROST).map(Pick::LearnedSpell)

    private fun pickFor(choice: CharacterClass.Choice): Pick = THE_RULEBOOK_WITH_COMPANIONS.policyPick(
        PickAhead(Level.of(1), choice, 0, offered, buildOf().built()),
        WIZARD,
        ScriptedDice(listOf(2)),
    )

    @Test
    fun `a companion learns a cantrip among those that act`() {
        // Given
        val expected = Pick.LearnedSpell(RAY_OF_FROST)

        // When
        val actual = pickFor(CharacterClass.Choice.Cantrips(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion learns a spell among those that act`() {
        // Given
        val expected = Pick.LearnedSpell(RAY_OF_FROST)

        // When
        val actual = pickFor(CharacterClass.Choice.Spells(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion learns a spell of a feature's own list among those that act`() {
        // Given
        val expected = Pick.LearnedSpell(RAY_OF_FROST)

        // When
        val actual = pickFor(MAGICIAN_CANTRIP)

        // Then
        assertEquals(expected, actual)
    }
}
