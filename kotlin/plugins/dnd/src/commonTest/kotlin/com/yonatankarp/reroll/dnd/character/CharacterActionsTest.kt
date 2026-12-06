package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterActionsTest {
    private val fighterScores = fighterPregen(1).built().abilities
    private val rogueScores = roguePregen(1).built().abilities

    @Test
    fun `the fighter swings its longsword in one hand with a shield held`() {
        // Given: proficient, with Strength 17
        val expected = listOf(
            "Wielded(weapon=srd52:item/longsword) +5 Slashing 8:d8",
            "Wielded(weapon=srd52:item/shortbow) +3 Piercing 2:d6",
            "UnarmedStrike +5 Bludgeoning 4:",
        )

        // When
        val actual = theFighter().actions.map { described(it, fighterScores) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without a shield the fighter swings its longsword in both hands`() {
        // Given
        val fighter = theFighter(gear = listOf(longsword, worn(SrdEquipment.chainMail)))
        val expected = "Wielded(weapon=srd52:item/longsword) +5 Slashing 4:d10"

        // When
        val actual = described(fighter.actions.first(), fighterScores)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon no class trains the character with adds no proficiency bonus`() {
        // Given: the rogue's longsword, swung with Strength 8, beside a rapier and a hand crossbow it is trained with
        val rogue = theRogue(gear = listOf(longsword, rapier, handCrossbow))
        val expected = listOf(
            "Wielded(weapon=srd52:item/longsword) +-1 Slashing 0:d10",
            "Wielded(weapon=srd52:item/rapier) +5 Piercing 8:d8",
            "Wielded(weapon=srd52:item/hand-crossbow) +5 Piercing 4:d6",
            "UnarmedStrike +1 Bludgeoning 0:",
        )

        // When
        val actual = rogue.actions.map { described(it, rogueScores) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter level makes the rogue proficient with martial weapons`() {
        // Given: a longsword in one hand beside a shield, swung with Strength 8
        val rogue = theRogueWithAFighterLevel(
            listOf(longsword, worn(SrdEquipment.chainMail), held(SrdEquipment.shield)),
        )
        val expected = "Wielded(weapon=srd52:item/longsword) +1 Slashing 4:d8"

        // When
        val actual = described(rogue.actions.first(), rogueScores)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown weapon is thrown right after it is swung`() {
        // Given
        val rogue = theRogue(gear = listOf(dagger))
        val expected = listOf(
            "Wielded(weapon=srd52:item/dagger) +5 Piercing 4:d4",
            "Thrown(weapon=srd52:item/dagger) +5 Piercing 4:d4",
            "UnarmedStrike +1 Bludgeoning 0:",
        )

        // When
        val actual = rogue.actions.map { described(it, rogueScores) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon carried twice is listed once`() {
        // Given
        val rogue = theRogue(gear = listOf(dagger, dagger))
        val expected = listOf(
            "Wielded(weapon=srd52:item/dagger) +5 Piercing 4:d4",
            "Thrown(weapon=srd52:item/dagger) +5 Piercing 4:d4",
            "UnarmedStrike +1 Bludgeoning 0:",
        )

        // When
        val actual = rogue.actions.map { described(it, rogueScores) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a versatile weapon is thrown in one hand even when swung in both`() {
        // Given: a spear without a shield, swung with Strength 8 by a rogue trained with simple weapons
        val rogue = theRogue(gear = listOf(spear))
        val expected = listOf(
            "Wielded(weapon=srd52:item/spear) +1 Piercing 4:d8",
            "Thrown(weapon=srd52:item/spear) +1 Piercing 0:d6",
        )

        // When
        val actual = rogue.actions.take(2).map { described(it, rogueScores) }

        // Then
        assertEquals(expected, actual)
    }
}
