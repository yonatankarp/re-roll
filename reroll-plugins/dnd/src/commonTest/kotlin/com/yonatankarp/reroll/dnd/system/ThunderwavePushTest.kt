package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a failed save against Thunderwave pushes a creature: 10 feet straight away from the wizard, a square at a time
// on each axis, stopping at the map's edge, a wall or another living creature. Each goblin rolls 2 on its save and the
// 2d8 come to 8.

/** The wizard on [at] with [others] standing about, on [terrain] (open ground of 30 by 30 unless the test draws some). */
private fun theWizardOn(at: Square, vararg others: Pair<Actor, Square>, walls: List<Square> = emptyList()) = anArena(
    aThunderingWizard() to at, *others,
    terrain = terrainOf(List(30) { ".".repeat(30) }.marked('#', *walls.toTypedArray())),
)

/** Where the goblins failing their saves end up. */
private fun pushesOf(events: List<Occurrence<DndEvent>>) = events.filter { it is Occurrence.Own && it.event is DndEvent.Moved }

class ThunderwavePushTest {
    @Test
    fun `a goblin against the map's edge stays where it is`() {
        // Given
        val fight = theWizardOn(Square(5, 1), aGoblin(hp = 20) to Square(5, 0))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = pushesOf(fight.thundering(Square(5, 0), 3, 5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin a square from the edge is pushed to it`() {
        // Given
        val fight = theWizardOn(Square(5, 2), aGoblin(hp = 20) to Square(5, 1))
        val expected = listOf(pushed(GOBLIN, Square(5, 0), path = through("5,1 5,0")))

        // When
        val actual = pushesOf(fight.thundering(Square(5, 1), 3, 5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin stops beside another goblin in its way, which saves`() {
        // Given
        val fight = theWizardOn(THE_WIZARDS_SQUARE, aGoblin(hp = 20) to Square(5, 4), aGoblin(GOBLIN_2, hp = 20) to Square(5, 2))
        val expected = listOf(
            savingAgainstThunder(GOBLIN, 2), thundered(GOBLIN, 8), pushed(GOBLIN, Square(5, 3), path = through("5,4 5,3")), savingAgainstThunder(GOBLIN_2, 19),
            thundered(GOBLIN_2, 4),
        )

        // When
        val actual = fight.thundering(Square(5, 4), 3, 5, 2, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with another just outside the cube behind it does not move`() {
        // Given
        val fight = theWizardOn(THE_WIZARDS_SQUARE, aGoblin(hp = 20) to Square(5, 2), aGoblin(GOBLIN_2, hp = 20) to Square(5, 1))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = pushesOf(fight.thundering(Square(5, 4), 3, 5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin diagonal to the wizard is pushed diagonally`() {
        // Given
        val fight = theWizardOn(THE_WIZARDS_SQUARE, aGoblin(hp = 20) to Square(6, 4))
        val expected = listOf(pushed(GOBLIN, Square(8, 2), path = through("6,4 7,3 8,2")))

        // When
        val actual = pushesOf(fight.thundering(Square(6, 4), 3, 5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin off the wizard's lines is pushed a square at a time on each axis`() {
        // Given
        val fight = theWizardOn(THE_WIZARDS_SQUARE, aGoblin(hp = 20) to Square(7, 4))
        val expected = listOf(pushed(GOBLIN, Square(9, 2), path = through("7,4 8,3 9,2")))

        // When
        val actual = pushesOf(fight.thundering(Square(6, 5), 3, 5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin stops at a wall`() {
        // Given
        val fight = theWizardOn(THE_WIZARDS_SQUARE, aGoblin(hp = 20) to Square(5, 4), walls = listOf(Square(5, 2)))
        val expected = listOf(pushed(GOBLIN, Square(5, 3), path = through("5,4 5,3")))

        // When
        val actual = pushesOf(fight.thundering(Square(5, 4), 3, 5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the damage drops is pushed all the same`() {
        // Given
        val fight = theWizardOn(THE_WIZARDS_SQUARE, aGoblin(hp = 5) to Square(5, 4))
        val expected = listOf(pushed(GOBLIN, Square(5, 2), path = through("5,4 5,3 5,2")))

        // When
        val actual = pushesOf(fight.thundering(Square(5, 4), 3, 5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin pushed first leaves the way open for the one it stood in front of`() {
        // Given: the far goblin's turn comes first
        val fight = theWizardOn(THE_WIZARDS_SQUARE, aGoblin(GOBLIN_2, hp = 20) to Square(5, 3), aGoblin(hp = 20) to Square(5, 4))
        val expected = listOf(pushed(GOBLIN_2, Square(5, 1), path = through("5,3 5,2 5,1")), pushed(GOBLIN, Square(5, 2), path = through("5,4 5,3 5,2")))

        // When
        val actual = pushesOf(fight.thundering(Square(5, 4), 3, 5, 2, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend behind a goblin is pushed into the square the goblin was pushed from`() {
        // Given
        val fight = theWizardOn(THE_WIZARDS_SQUARE, aGoblin() to Square(5, 3), anAlly() to Square(5, 4))
        val expected = listOf(pushed(GOBLIN, Square(5, 1), path = through("5,3 5,2 5,1")), pushed(ALLY, Square(5, 2), path = through("5,4 5,3 5,2")))

        // When
        val actual = pushesOf(fight.thundering(Square(5, 4), 3, 5, 2, 3))

        // Then
        assertEquals(expected, actual)
    }
}
