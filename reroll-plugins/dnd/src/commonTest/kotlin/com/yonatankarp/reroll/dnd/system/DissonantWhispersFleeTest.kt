package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a goblin failing its save against Dissonant Whispers flees with its Reaction: its own move, as far from the
// wizard as its speed takes it, to the farthest square it can reach, the one nearest straight away of equals. Each
// goblin rolls 2 on its save and the 3d6 come to 12, which a goblin of 30 Hit Points survives.

class DissonantWhispersFleeTest {
    @Test
    fun `a goblin against the map's edge flees along it`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 2), aSturdyGoblin() to Square(5, 0))
        val expected = theGoblinFleeingTo(Square(11, 0), path = through("5,0 6,0 7,0 8,0 9,0 10,0 11,0"))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin three squares from the edge stops at it`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 6), aSturdyGoblin() to Square(5, 3))
        val expected = theGoblinFleeingTo(Square(5, 0), path = through("5,3 4,2 4,1 5,0"))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin off the diagonal flees along it`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 10), aSturdyGoblin() to Square(7, 8))
        val expected = theGoblinFleeingTo(Square(13, 2), path = through("7,8 8,7 9,6 10,5 11,4 12,3 13,2"))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in a corridor passes another right behind it`() {
        // Given
        val fight = anArena(
            aWhisperingWizard() to Square(0, 11), aSturdyGoblin() to Square(0, 9), aSturdyGoblin(GOBLIN_2) to Square(0, 8),
            terrain = openGround(1, 12),
        )
        val expected = theGoblinFleeingTo(Square(0, 3), path = through("0,9 0,8 0,7 0,6 0,5 0,4 0,3"))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in a corridor crosses the fallen fighter as difficult terrain`() {
        // Given
        val fight = anArena(
            aWhisperingWizard() to Square(0, 11), aSturdyGoblin() to Square(0, 9), fighter(ActorId("fighter"), hp = 0) to Square(0, 8),
            terrain = openGround(1, 12),
        )
        val expected = theGoblinFleeingTo(Square(0, 4), path = through("0,9 0,8 0,7 0,6 0,5 0,4"))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at the far end of a corridor stays and keeps its reaction`() {
        // Given
        val fight = anArena(aWhisperingWizard() to Square(0, 0), aSturdyGoblin() to Square(2, 0), terrain = openGround(3, 1))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with room only as far away as it stands stays and keeps its reaction`() {
        // Given
        val fight = anArena(aWhisperingWizard() to Square(0, 0), aSturdyGoblin() to Square(2, 0), terrain = openGround(3, 2))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept off the square straight away takes the cheaper of the two beside it`() {
        // Given
        val walled = groundWith(walls = setOf(Square(5, 0)), difficult = setOf(Square(4, 0)))
        val fight = anArena(aWhisperingWizard() to Square(5, 8), aSturdyGoblin() to Square(5, 4), terrain = walled)
        val expected = theGoblinFleeingTo(Square(6, 0), path = through("5,4 4,3 4,2 5,1 6,0"))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone goblin crawls half as far`() {
        // Given
        val prone = aGoblin(hp = 30, effects = listOf(given(Condition.Prone, ActorId.PLAYER)))
        val fight = theWhisperingWizardOn(Square(5, 10), prone to Square(5, 8))
        val expected = theGoblinFleeingTo(Square(5, 5), path = through("5,8 4,7 4,6 5,5"))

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
        val expected = theGoblinFleeingTo(Square(5, 4), path = through("5,8 4,7 3,6 4,5 5,4"))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slowed goblin flees 20 feet`() {
        // Given
        val slowed = aGoblin(hp = 30, effects = listOf(slowedBy(ActorId.PLAYER)))
        val fight = theWhisperingWizardOn(Square(5, 10), slowed to Square(5, 8))
        val expected = theGoblinFleeingTo(Square(5, 4), path = through("5,8 4,7 3,6 4,5 5,4"))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin flees half as far over difficult terrain`() {
        // Given
        val rough = groundWith(difficult = (0..9).flatMap { squaresOfRow(it, 0, 29) }.toSet())
        val fight = anArena(aWhisperingWizard() to Square(5, 10), aSturdyGoblin() to Square(5, 8), terrain = rough)
        val expected = theGoblinFleeingTo(Square(5, 5), path = through("5,8 4,7 4,6 5,5"))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin grappling the fighter drags it along`() {
        // Given
        val held = fighter(ActorId("fighter"), effects = listOf(grappledBy(GOBLIN)))
        val fight = anArena(
            aWhisperingWizard() to Square(0, 3), aSturdyGoblin() to Square(0, 2), held to Square(1, 2), terrain = openGround(2, 4),
        )
        val expected = theGoblinFleeingTo(Square(0, 0), path = through("0,2 0,1 0,0")) + Occurrence.Own(DndEvent.Moved(ActorId("fighter"), Square(0, 1), 0))

        // When
        val actual = fight.fleeingOf(3, 4, 5, 2, 1)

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
