package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A creature is incapacitated by an incapacitating condition, wherever the effect comes among the others, when two
 * give it, whoever gave it, and whatever the creature's Hit Points.
 */
class IncapacitatedTest {
    private val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
    private val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
    private val stunned = conditionFrom(Condition.Stunned)
    private val stunnedAgain = conditionFrom(Condition.Stunned, source = "spell:contagion", caster = ALLY)

    @Test
    fun `a stunned creature is incapacitated when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(stunned, toppled, bane))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, stunned, bane))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, stunned))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(stunned, stunnedAgain))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature at 0 hit points is incapacitated`() {
        // Given
        val creature = aDyingHero().withEffects(conditionFrom(Condition.Stunned))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature that is stable is incapacitated`() {
        // Given
        val creature = aStableHero().withEffects(conditionFrom(Condition.Stunned))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature dead of its failures is incapacitated`() {
        // Given
        val creature = aHeroDeadOfFailures().withEffects(conditionFrom(Condition.Stunned))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature that gave itself the effect is incapacitated`() {
        // Given
        val creature = hero(effects = listOf(conditionFrom(Condition.Stunned, caster = HERO)))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature given the effect by another caster alone is incapacitated`() {
        // Given
        val creature = hero(effects = listOf(conditionFrom(Condition.Stunned, caster = ALLY)))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature stunned and paralyzed is incapacitated`() {
        // Given
        val first = conditionFrom(Condition.Stunned)
        val second = conditionFrom(Condition.Paralyzed, source = "spell:hold-monster")
        val creature = hero(effects = listOf(first, second))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }
}
