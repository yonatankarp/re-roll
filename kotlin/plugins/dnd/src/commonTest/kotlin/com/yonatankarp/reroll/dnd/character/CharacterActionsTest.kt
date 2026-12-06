package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterActionsTest {
    @Test
    fun `weapons come in the order carried and the unarmed strike last`() {
        // Given
        val expected = listOf(swing("longsword"), swing("shortbow"), KnownAction.Id.UnarmedStrike)

        // When
        val actual = theFighter().actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter swings its longsword at plus five`() {
        // Given: proficient, with Strength 17
        val expected = 5

        // When
        val actual = actionOf(theFighter(), swing("longsword")).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a shield held the fighter swings its longsword in one hand`() {
        // Given
        val scores = fighterPregen(1).built().abilities
        val expected = listOf("Slashing 8:d8")

        // When
        val actual = rolled(actionOf(theFighter(), swing("longsword")), scores)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without a shield the fighter swings its longsword in both hands`() {
        // Given
        val scores = fighterPregen(1).built().abilities
        val expected = listOf("Slashing 4:d10")

        // When
        val actual = rolled(actionOf(theFighter(gear = listOf(longsword, chainMail)), swing("longsword")), scores)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield held keeps a versatile weapon in one hand even untrained with shields`() {
        // Given: the rogue's spear beside a shield it is not trained with
        val scores = roguePregen(1).built().abilities
        val rogue = theRogue(gear = listOf(spear, shield))
        val expected = listOf("Piercing 0:d6", "Piercing 0:d6")

        // When
        val actual = listOf(swing("spear"), throwOf("spear")).flatMap { rolled(actionOf(rogue, it), scores) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon no class trains the character with adds no proficiency bonus`() {
        // Given: the rogue's longsword, swung with Strength 8
        val expected = -1

        // When
        val actual = actionOf(theRogue(gear = listOf(longsword)), swing("longsword")).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon thrown without training adds no proficiency bonus either`() {
        // Given: the rogue's trident thrown with Strength 8
        val rogue = theRogue(gear = listOf(wielded("trident", SrdEquipment.trident)))
        val expected = -1

        // When
        val actual = actionOf(rogue, throwOf("trident")).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a versatile weapon swung in both hands is thrown with its one handed die`() {
        // Given: the rogue's trident, a d10 in both hands and a d8 thrown
        val scores = roguePregen(1).built().abilities
        val rogue = theRogue(gear = listOf(wielded("trident", SrdEquipment.trident)))
        val expected = listOf("Piercing 0:d10", "Piercing 4:d8")

        // When
        val actual = listOf(swing("trident"), throwOf("trident")).flatMap { rolled(actionOf(rogue, it), scores) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue is proficient with a finesse martial weapon`() {
        // Given: a rapier, with Dexterity 17
        val expected = 5

        // When
        val actual = actionOf(theRogue(gear = listOf(rapier)), swing("rapier")).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level three the rogue swings its shortsword at plus five`() {
        // Given
        val expected = 5

        // When
        val actual = actionOf(theRogue(level = 3), swing("shortsword")).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter level after a rogue level makes it proficient with martial weapons`() {
        // Given: a longsword in one hand beside a shield, swung with Strength 8
        val rogue = theRogueWithAFighterLevel(listOf(longsword, chainMail, shield))
        val expected = 1

        // When
        val actual = actionOf(rogue, swing("longsword")).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue level after a fighter level leaves it proficient with martial weapons`() {
        // Given: a longsword in one hand beside a shield, swung with Strength 17
        val character = theFighterThenRogue(listOf(chainMail, shield, longsword))
        val expected = 5

        // When
        val actual = actionOf(character, swing("longsword")).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown weapon is thrown right after it is swung`() {
        // Given
        val expected = listOf(swing("dagger"), throwOf("dagger"), KnownAction.Id.UnarmedStrike)

        // When
        val actual = theRogue(gear = listOf(dagger)).actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon carried twice is listed once`() {
        // Given
        val expected = listOf(swing("dagger"), throwOf("dagger"), KnownAction.Id.UnarmedStrike)

        // When
        val actual = theRogue(gear = listOf(dagger, dagger)).actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two weapons alike but of different content are listed apart`() {
        // Given: a dagger and a made-up dagger with the same numbers
        val rogue = theRogue(gear = listOf(dagger, wielded("made-up-dagger", SrdEquipment.dagger)))
        val expected = listOf(
            swing("dagger"), throwOf("dagger"), swing("made-up-dagger"), throwOf("made-up-dagger"),
            KnownAction.Id.UnarmedStrike,
        )

        // When
        val actual = rogue.actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a versatile weapon is thrown in one hand even when swung in both`() {
        // Given: a spear without a shield
        val scores = roguePregen(1).built().abilities
        val rogue = theRogue(gear = listOf(spear))
        val expected = listOf("Piercing 4:d8", "Piercing 0:d6")

        // When
        val actual = listOf(swing("spear"), throwOf("spear")).flatMap { rolled(actionOf(rogue, it), scores) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the unarmed strike uses strength with proficiency`() {
        // Given: the rogue's Strength 8
        val expected = 1

        // When
        val actual = actionOf(theRogue(), KnownAction.Id.UnarmedStrike).attack.bonus

        // Then
        assertEquals(expected, actual)
    }
}
