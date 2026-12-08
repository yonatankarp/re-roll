package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.MAGICIAN_CANTRIP
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_MIND
import com.yonatankarp.reroll.dnd.character.TAKING_PACT_OF_THE_TOME
import com.yonatankarp.reroll.dnd.character.TOME_CANTRIPS
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.feature.MAGICIAN
import com.yonatankarp.reroll.dnd.feature.PRIMAL_ORDER
import com.yonatankarp.reroll.dnd.feature.WARDEN
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.LIGHT
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What a pick at a level asks besides, once the level's own choices are answered: the Book of Shadows' cantrips after
// Pact of the Tome, the Magician's cantrip after Primal Order's Magician, an invocation's before a variant's.
class PicksAskedAfterTest {
    private val primalOrder = CharacterClass.Choice.Variant(PRIMAL_ORDER, mapOf(MAGICIAN to listOf(MAGICIAN_CANTRIP)))

    private val invocations = CharacterClass.Choice.Invocations(1, listOf(TAKING_PACT_OF_THE_TOME, TAKING_ELDRITCH_MIND))

    // A caster of the three cantrips whose first level asks [asked].
    private fun casterAsking(vararg asked: CharacterClass.Choice) = characterClass(
        "srd52:class/warlock",
        choices = mapOf(Level.of(1) to asked.toList()),
        spellList = listOf(LIGHT, MAGE_HAND, RAY_OF_FROST),
    )

    private fun nextAsked(characterClass: CharacterClass, vararg answered: CharacterBuild.Answer): CharacterClass.Choice? =
        THE_RULEBOOK_WITH_COMPANIONS.nextPick(characterClass, Level.of(1), answered.toList()) { some ->
            buildOf(levels = listOf(level(characterClass, *some.toTypedArray()))).built()
        }?.choice

    @Test
    fun `the magician's cantrip is asked once the level's own picks are made`() {
        // Given
        val druid = casterAsking(CharacterClass.Choice.Cantrips(1), primalOrder)
        val expected = MAGICIAN_CANTRIP

        // When
        val actual = nextAsked(druid, CharacterBuild.Answer.Spells(listOf(RAY_OF_FROST)), CharacterBuild.Answer.Variant(MAGICIAN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warden asks nothing more`() {
        // Given
        val druid = casterAsking(CharacterClass.Choice.Cantrips(1), primalOrder)

        // When
        val actual = nextAsked(druid, CharacterBuild.Answer.Spells(listOf(RAY_OF_FROST)), CharacterBuild.Answer.Variant(WARDEN))

        // Then
        assertNull(actual)
    }

    @Test
    fun `pact of the tome's cantrips are asked after the level's own cantrip`() {
        // Given
        val warlock = casterAsking(invocations, CharacterClass.Choice.Cantrips(1))
        val expected = TOME_CANTRIPS

        // When
        val actual = nextAsked(
            warlock, CharacterBuild.Answer.Invocation(TAKING_PACT_OF_THE_TOME), CharacterBuild.Answer.Spells(listOf(RAY_OF_FROST)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation that asks nothing more is followed by nothing`() {
        // Given
        val warlock = casterAsking(invocations, CharacterClass.Choice.Cantrips(1))

        // When
        val actual = nextAsked(
            warlock, CharacterBuild.Answer.Invocation(TAKING_ELDRITCH_MIND), CharacterBuild.Answer.Spells(listOf(RAY_OF_FROST)),
        )

        // Then
        assertNull(actual)
    }

    @Test
    fun `an invocation's picks are asked before a variant's`() {
        // Given
        val both = casterAsking(primalOrder, invocations)
        val expected = TOME_CANTRIPS

        // When
        val actual = nextAsked(both, CharacterBuild.Answer.Variant(MAGICIAN), CharacterBuild.Answer.Invocation(TAKING_PACT_OF_THE_TOME))

        // Then
        assertEquals(expected, actual)
    }
}
