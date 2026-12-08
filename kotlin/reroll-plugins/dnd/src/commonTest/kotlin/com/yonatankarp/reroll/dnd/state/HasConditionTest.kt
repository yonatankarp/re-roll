package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A creature has a condition an effect gives it, wherever the effect comes among the others, when two give it, whoever
 * gave it, and whatever the creature's Hit Points.
 */
class HasConditionTest {
    private val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
    private val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
    private val poisoned = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
    private val poisonedAgain = conditionFrom(Condition.Poisoned, source = "spell:ray-of-sickness", caster = ALLY)

    @Test
    fun `a poisoned creature has the condition when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(poisoned, toppled, bane))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature has the condition when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, poisoned, bane))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature has the condition when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, poisoned))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature has the condition when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(poisoned, poisonedAgain))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature at 0 hit points has the condition`() {
        // Given
        val creature = aDyingHero().withEffects(conditionFrom(Condition.Poisoned, source = "monster:poison-spray"))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature that is stable has the condition`() {
        // Given
        val creature = aStableHero().withEffects(conditionFrom(Condition.Poisoned, source = "monster:poison-spray"))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature dead of its failures has the condition`() {
        // Given
        val effect = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
        val creature = aHeroDeadOfFailures().withEffects(effect)
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature that gave itself the effect has the condition`() {
        // Given
        val effect = conditionFrom(Condition.Poisoned, source = "monster:poison-spray", caster = HERO)
        val creature = hero(effects = listOf(effect))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature given the effect by another caster alone has the condition`() {
        // Given
        val effect = conditionFrom(Condition.Poisoned, source = "monster:poison-spray", caster = ALLY)
        val creature = hero(effects = listOf(effect))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points without the condition does not have it`() {
        // Given
        val creature = aDyingHero()
        val expected = false

        // When
        val actual = creature.has(Condition.Unconscious)

        // Then
        assertEquals(expected, actual)
    }
}
