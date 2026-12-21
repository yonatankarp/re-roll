package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A creature is unconscious with the condition, or at 0 Hit Points, wherever the effect comes among the others, when
 * two give it, whoever gave it, and whatever the creature's Hit Points.
 */
class UnconsciousTest {
    private val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
    private val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
    private val asleep = conditionFrom(Condition.Unconscious, source = "spell:sleep")
    private val asleepAgain = conditionFrom(Condition.Unconscious, source = "spell:sleep", caster = ALLY)

    @Test
    fun `an unconscious creature is unconscious when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(asleep, toppled, bane))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature is unconscious when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, asleep, bane))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature is unconscious when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, asleep))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature is unconscious when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(asleep, asleepAgain))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points with temporary hit points is unconscious`() {
        // Given
        val creature = hero(hp = 0, effects = listOf(toppled))
        val expected = true

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 5)).isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature at 0 hit points is unconscious`() {
        // Given
        val creature = aDyingHero().withEffects(conditionFrom(Condition.Unconscious, source = "spell:sleep"))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature that is stable is unconscious`() {
        // Given
        val creature = aStableHero().withEffects(conditionFrom(Condition.Unconscious, source = "spell:sleep"))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature dead of its failures is unconscious`() {
        // Given
        val creature = aHeroDeadOfFailures().withEffects(conditionFrom(Condition.Unconscious, source = "spell:sleep"))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature that gave itself the effect is unconscious`() {
        // Given
        val effect = conditionFrom(Condition.Unconscious, source = "spell:sleep", caster = HERO)
        val creature = hero(effects = listOf(effect))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature given the effect by another caster alone is unconscious`() {
        // Given
        val effect = conditionFrom(Condition.Unconscious, source = "spell:sleep", caster = ALLY)
        val creature = hero(effects = listOf(effect))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }
}
