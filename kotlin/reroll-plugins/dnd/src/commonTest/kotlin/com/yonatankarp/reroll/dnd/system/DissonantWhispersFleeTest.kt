package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a goblin failing its save against Dissonant Whispers flees with its Reaction: its walking speed straight away
// from the wizard, a square at a time on each axis, stopping at the map's edge or another creature. Each goblin rolls 2
// on its save and the 3d6 come to 12, which a goblin of 30 Hit Points survives.

class DissonantWhispersFleeTest {
    @Test
    fun `a goblin against the map's edge stays and keeps its reaction`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 2), aSturdyGoblin() to Square(5, 0))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin three squares from the edge stops at it`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 6), aSturdyGoblin() to Square(5, 3))
        val expected = theGoblinFleeingTo(Square(5, 0))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin off the diagonal flees along it`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 10), aSturdyGoblin() to Square(7, 8))
        val expected = theGoblinFleeingTo(Square(13, 2))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with another right behind it stays and keeps its reaction`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 10), aSturdyGoblin() to Square(5, 8), aSturdyGoblin(GOBLIN_2) to Square(5, 7))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin stops beside another three squares behind it`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 10), aSturdyGoblin() to Square(5, 8), aSturdyGoblin(GOBLIN_2) to Square(5, 4))
        val expected = theGoblinFleeingTo(Square(5, 5))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the wizard flees its full 30 feet`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 10), aSturdyGoblin() to Square(5, 9))
        val expected = theGoblinFleeingTo(Square(5, 3))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone goblin flees its full 30 feet`() {
        // Given
        val prone = aGoblin(hp = 30, effects = listOf(given(Condition.Prone, ActorId.PLAYER)))
        val fight = theWhisperingWizardOn(Square(5, 10), prone to Square(5, 8))
        val expected = theGoblinFleeingTo(Square(5, 2))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with two levels of exhaustion flees 20 feet`() {
        // Given
        val exhausted = aGoblin(hp = 30, exhaustion = 2)
        val fight = theWhisperingWizardOn(Square(5, 10), exhausted to Square(5, 8))
        val expected = theGoblinFleeingTo(Square(5, 4))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed goblin can take no reaction, so it stays`() {
        // Given
        val paralyzed = aGoblin(hp = 30, effects = listOf(given(Condition.Paralyzed, ActorId.PLAYER)))
        val fight = theWhisperingWizardOn(Square(5, 10), paralyzed to Square(5, 8))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }
}
