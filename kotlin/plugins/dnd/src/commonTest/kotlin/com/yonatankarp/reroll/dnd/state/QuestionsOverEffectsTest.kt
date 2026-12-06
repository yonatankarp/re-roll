package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each question over a creature's effects finds the effect wherever it comes among them, and when two give it. */
class QuestionsOverEffectsTest {
    private val TOPPLED = conditionFrom(Condition.Prone, source = "mastery:topple")
    private val BANE = conditionFrom(Condition.Frightened, source = "spell:bane")
    private val ASLEEP = conditionFrom(Condition.Unconscious, source = "spell:sleep")
    private val ASLEEP_AGAIN = conditionFrom(Condition.Unconscious, source = "spell:sleep", caster = ALLY)
    private val CHILLED = noHealingFrom()
    private val CHILLED_AGAIN = noHealingFrom(caster = ALLY)
    private val POISONED = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
    private val POISONED_AGAIN = conditionFrom(Condition.Poisoned, source = "spell:ray-of-sickness", caster = ALLY)
    private val RESTRAINED = conditionFrom(Condition.Restrained, source = "spell:web")
    private val RESTRAINED_AGAIN = conditionFrom(Condition.Restrained, source = "item:net", caster = ALLY)
    private val STUNNED = conditionFrom(Condition.Stunned)
    private val STUNNED_AGAIN = conditionFrom(Condition.Stunned, source = "spell:contagion", caster = ALLY)

    @Test
    fun `a poisoned creature has the condition when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(POISONED, TOPPLED, BANE))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature has the condition when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, POISONED, BANE))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature has the condition when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, BANE, POISONED))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature has the condition when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(POISONED, POISONED_AGAIN))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(STUNNED, TOPPLED, BANE))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, STUNNED, BANE))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, BANE, STUNNED))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(STUNNED, STUNNED_AGAIN))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(RESTRAINED, TOPPLED, BANE))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, RESTRAINED, BANE))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, BANE, RESTRAINED))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(RESTRAINED, RESTRAINED_AGAIN))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(CHILLED, TOPPLED, BANE))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, CHILLED, BANE))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, BANE, CHILLED))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(CHILLED, CHILLED_AGAIN))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a unconscious creature is unconscious when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(ASLEEP, TOPPLED, BANE))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a unconscious creature is unconscious when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, ASLEEP, BANE))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a unconscious creature is unconscious when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(TOPPLED, BANE, ASLEEP))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a unconscious creature is unconscious when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(ASLEEP, ASLEEP_AGAIN))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points with temporary hit points is unconscious`() {
        // Given
        val creature = hero(hp = 0, effects = listOf(TOPPLED))
        val expected = true

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 5)).isUnconscious

        // Then
        assertEquals(expected, actual)
    }
}
