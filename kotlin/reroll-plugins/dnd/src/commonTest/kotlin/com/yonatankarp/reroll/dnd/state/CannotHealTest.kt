package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A creature cannot heal under a hold on healing, wherever the effect comes among the others, when two give it,
 * whoever gave it, and whatever the creature's Hit Points.
 */
class CannotHealTest {
    private val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
    private val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
    private val chilled = noHealingFrom()
    private val chilledAgain = noHealingFrom(caster = ALLY)

    @Test
    fun `a creature under a hold on healing cannot heal when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(chilled, toppled, bane))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, chilled, bane))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, chilled))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(chilled, chilledAgain))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing at 0 hit points cannot heal`() {
        // Given
        val creature = aDyingHero().withEffects(noHealingFrom())
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing that is stable cannot heal`() {
        // Given
        val creature = aStableHero().withEffects(noHealingFrom())
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing dead of its failures cannot heal`() {
        // Given
        val creature = aHeroDeadOfFailures().withEffects(noHealingFrom())
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing that gave itself the effect cannot heal`() {
        // Given
        val creature = hero(effects = listOf(noHealingFrom(caster = HERO)))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing given the effect by another caster alone cannot heal`() {
        // Given
        val creature = hero(effects = listOf(noHealingFrom(caster = ALLY)))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points without a hold on healing can heal`() {
        // Given
        val creature = aDyingHero()
        val expected = false

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }
}
