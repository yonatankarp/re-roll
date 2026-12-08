package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// When the barbarian may rage: with its Bonus Action left and a rage left of its two, offered among its attacks after
// the weapons it carries and before its Unarmed Strike.

class RageOfferedTest {
    @Test
    fun `a fresh barbarian may rage between its weapons and its unarmed strike`() {
        // Given
        val expected = listOf(
            "weapon:srd52:item/longsword|goblin", "weapon:srd52:item/shortbow|goblin", "weapon:srd52:item/dagger|goblin",
            "throw:srd52:item/dagger|goblin", RAGE_OPTION.id.value, "unarmed-strike|goblin",
        )

        // When
        val actual = aGoblinBesideTheBarbarian().offeredTurn().map { it.id.value }.take(expected.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rage is offered under its name`() {
        // Given
        val expected = RAGE_OPTION

        // When
        val actual = aGoblinBesideTheBarbarian().offeredTurn().single { it.id == RAGE_OPTION.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian with one of its two rages spent may still rage`() {
        // Given
        val expected = listOf(RAGE_OPTION.id.value)

        // When
        val actual = featuresOffered(aGoblinBesideTheBarbarian(aBarbarian(spent = usesSpent("rage" to 1))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian with both rages spent may not rage`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(aGoblinBesideTheBarbarian(aBarbarian(spent = usesSpent("rage" to 2))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian with its bonus action spent may not rage`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(aGoblinBesideTheBarbarian(aBarbarian(budget = BONUS_ACTION_SPENT)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian with a fresh turn is offered rage again`() {
        // Given
        val raging = aBarbarian(*raged(101).toTypedArray())
        val expected = listOf(RAGE_OPTION.id.value)

        // When
        val actual = featuresOffered(aGoblinBesideTheBarbarian(raging))

        // Then
        assertEquals(expected, actual)
    }
}
