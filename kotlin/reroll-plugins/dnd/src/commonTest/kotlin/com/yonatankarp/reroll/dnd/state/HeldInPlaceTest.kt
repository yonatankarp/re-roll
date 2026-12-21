package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A creature is held in place by a condition that leaves it no speed, wherever the effect comes among the others, when
 * two give it, whoever gave it, and whatever the creature's Hit Points.
 */
class HeldInPlaceTest {
    private val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
    private val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
    private val restrained = conditionFrom(Condition.Restrained, source = "spell:web")
    private val restrainedAgain = conditionFrom(Condition.Restrained, source = "item:net", caster = ALLY)

    @Test
    fun `a restrained creature is held in place when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(restrained, toppled, bane))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, restrained, bane))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, restrained))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(restrained, restrainedAgain))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature at 0 hit points is held in place`() {
        // Given
        val creature = aDyingHero().withEffects(conditionFrom(Condition.Restrained, source = "spell:web"))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature that is stable is held in place`() {
        // Given
        val creature = aStableHero().withEffects(conditionFrom(Condition.Restrained, source = "spell:web"))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature dead of its failures is held in place`() {
        // Given
        val creature = aHeroDeadOfFailures().withEffects(conditionFrom(Condition.Restrained, source = "spell:web"))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature that gave itself the effect is held in place`() {
        // Given
        val creature = hero(effects = listOf(conditionFrom(Condition.Restrained, source = "spell:web", caster = HERO)))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature given the effect by another caster alone is held in place`() {
        // Given
        val creature = hero(effects = listOf(conditionFrom(Condition.Restrained, source = "spell:web", caster = ALLY)))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature grappled and restrained is held in place`() {
        // Given
        val first = conditionFrom(Condition.Grappled, source = "action:grapple")
        val second = conditionFrom(Condition.Restrained, source = "spell:web")
        val creature = hero(effects = listOf(first, second))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points without a condition is not held in place`() {
        // Given
        val creature = aDyingHero()
        val expected = false

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }
}
