package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.face
import kotlin.test.Test
import kotlin.test.assertEquals

class EffectsThroughOtherEventsTest {
    private val held = listOf(
        conditionFrom(Condition.Restrained, source = "spell:web"),
        conditionFrom(Condition.Frightened, source = "spell:bane"),
        noHealingFrom(),
    )

    @Test
    fun `damage leaves the effects on a creature`() {
        // Given
        val creature = hero(effects = held)
        val expected = held

        // When
        val actual = creature.after(damaged(HERO, 3)).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that drops a creature to 0 leaves its effects`() {
        // Given
        val creature = hero(effects = held)
        val expected = held

        // When
        val actual = creature.after(damaged(HERO, 20)).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing leaves the effects on a creature`() {
        // Given
        val creature = hero(effects = held)
        val expected = held

        // When
        val actual = creature.after(DndEvent.Healed(HERO, 2)).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points leave the effects on a creature`() {
        // Given
        val creature = hero(effects = held)
        val expected = held

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 4)).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save leaves the effects on a creature`() {
        // Given
        val creature = hero(hp = 0, effects = held)
        val expected = held

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(12), 12)).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising leaves the effects on a creature`() {
        // Given
        val creature = hero(hp = 0, effects = held)
        val expected = held

        // When
        val actual = creature.after(DndEvent.Stabilized(HERO)).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `exhaustion leaves the effects on a creature`() {
        // Given
        val creature = hero(effects = held)
        val expected = held

        // When
        val actual = creature.after(DndEvent.ExhaustionChanged(HERO, 1)).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dying of exhaustion leaves the effects on the creature`() {
        // Given
        val creature = hero(exhaustion = 6, effects = held)
        val expected = held

        // When
        val actual = creature.after(DndEvent.ExhaustedToDeath(HERO)).effects

        // Then
        assertEquals(expected, actual)
    }
}
