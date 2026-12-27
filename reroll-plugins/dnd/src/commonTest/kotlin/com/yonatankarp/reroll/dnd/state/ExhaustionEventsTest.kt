package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

class ExhaustionEventsTest {
    @Test
    fun `a level of exhaustion below the sixth is only the change`() {
        // Given
        val rested = hero()
        val expected = listOf(Occurrence.Own(DndEvent.ExhaustionChanged(HERO, 1)))

        // When
        val actual = rested.exhaustionEvents(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the level that reaches the sixth kills the creature and defeats it`() {
        // Given
        val worn = hero(exhaustion = 5)
        val expected = listOf(
            Occurrence.Own(DndEvent.ExhaustionChanged(HERO, 1)),
            Occurrence.Own(DndEvent.ExhaustedToDeath(HERO)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(HERO)),
        )

        // When
        val actual = worn.exhaustionEvents(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `several levels that pass the sixth at once kill the creature`() {
        // Given
        val tired = hero(exhaustion = 4)
        val expected = listOf(
            Occurrence.Own(DndEvent.ExhaustionChanged(HERO, 5)),
            Occurrence.Own(DndEvent.ExhaustedToDeath(HERO)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(HERO)),
        )

        // When
        val actual = tired.exhaustionEvents(5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `levels that stop one short of the sixth are only the change`() {
        // Given
        val tired = hero(exhaustion = 3)
        val expected = listOf(Occurrence.Own(DndEvent.ExhaustionChanged(HERO, 2)))

        // When
        val actual = tired.exhaustionEvents(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature already at six levels does not die of exhaustion again`() {
        // Given
        val spent = hero(exhaustion = 6)
        val expected = listOf(Occurrence.Own(DndEvent.ExhaustionChanged(HERO, 1)))

        // When
        val actual = spent.exhaustionEvents(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature already dead of its wounds does not die of exhaustion`() {
        // Given
        val dead = hero(hp = 0, failures = 3, exhaustion = 5)
        val expected = listOf(Occurrence.Own(DndEvent.ExhaustionChanged(HERO, 1)))

        // When
        val actual = dead.exhaustionEvents(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying creature reaching the sixth level dies of exhaustion`() {
        // Given
        val dying = hero(hp = 0, exhaustion = 5)
        val expected = listOf(
            Occurrence.Own(DndEvent.ExhaustionChanged(HERO, 1)),
            Occurrence.Own(DndEvent.ExhaustedToDeath(HERO)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(HERO)),
        )

        // When
        val actual = dying.exhaustionEvents(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `seven levels at once from none kill the creature`() {
        // Given
        val rested = hero()
        val expected = listOf(
            Occurrence.Own(DndEvent.ExhaustionChanged(HERO, 7)),
            Occurrence.Own(DndEvent.ExhaustedToDeath(HERO)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(HERO)),
        )

        // When
        val actual = rested.exhaustionEvents(7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no change at five levels is only the change`() {
        // Given
        val worn = hero(exhaustion = 5)
        val expected = listOf(Occurrence.Own(DndEvent.ExhaustionChanged(HERO, 0)))

        // When
        val actual = worn.exhaustionEvents(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lost level at five levels is only the change`() {
        // Given
        val worn = hero(exhaustion = 5)
        val expected = listOf(Occurrence.Own(DndEvent.ExhaustionChanged(HERO, -1)))

        // When
        val actual = worn.exhaustionEvents(-1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy reaching the sixth level dies of exhaustion too`() {
        // Given
        val worn = foe(exhaustion = 5)
        val expected = listOf(
            Occurrence.Own(DndEvent.ExhaustionChanged(FOE, 1)),
            Occurrence.Own(DndEvent.ExhaustedToDeath(FOE)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(FOE)),
        )

        // When
        val actual = worn.exhaustionEvents(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the largest gain at five levels kills the creature`() {
        // Given
        val worn = hero(exhaustion = 5)
        val expected = listOf(
            Occurrence.Own(DndEvent.ExhaustionChanged(HERO, Int.MAX_VALUE)),
            Occurrence.Own(DndEvent.ExhaustedToDeath(HERO)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(HERO)),
        )

        // When
        val actual = worn.exhaustionEvents(Int.MAX_VALUE)

        // Then
        assertEquals(expected, actual)
    }
}
