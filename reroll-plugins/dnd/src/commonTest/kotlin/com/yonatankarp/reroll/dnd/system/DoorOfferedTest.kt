package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the fighter beside the door on 5,3 is offered to do with it on its turn.

class DoorOfferedTest {
    @Test
    fun `a shut door beside the fighter is offered opening`() {
        // Given
        val expected = listOf(doorOption(TurnChoice.Door.How.Open))

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Closed)).doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open door beside the fighter is offered shutting`() {
        // Given
        val expected = listOf(doorOption(TurnChoice.Door.How.Close))

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Open)).doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open door is not offered shutting on the fighter standing in the doorway`() {
        // Given
        val expected = emptyList<Option>()

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Open), at = THE_DOORWAY).doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open door is not offered shutting on an ally standing in the doorway`() {
        // Given
        val expected = emptyList<Option>()

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Open), others = arrayOf(anAlly() to THE_DOORWAY)).doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a locked door that can be forced is offered forcing`() {
        // Given
        val expected = listOf(doorOption(TurnChoice.Door.How.Force))

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Locked, forceDc = 15)).doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a locked door with no dc to force it is offered nothing`() {
        // Given
        val expected = emptyList<Option>()

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Locked)).doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a locked door is not offered forcing once the action is spent`() {
        // Given
        val spent = thePlayer(SRD_FIGHTER).let { it.copy(budget = it.budget.copy(action = false)) }
        val expected = emptyList<Option>()

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Locked, forceDc = 15), fighter = spent).doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door opened this turn leaves no door to open or shut this turn`() {
        // Given
        val handled = theFighterAtTheDoor(aDoor(MapObject.Door.Closed)).doorUsed(TurnChoice.Door.How.Open).state
        val expected = emptyList<Option>()

        // When
        val actual = handled.doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door shut this turn is not opened again this turn`() {
        // Given
        val handled = theFighterAtTheDoor(aDoor(MapObject.Door.Open)).doorUsed(TurnChoice.Door.How.Close).state
        val expected = emptyList<Option>()

        // When
        val actual = handled.doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door 10 feet off is offered nothing`() {
        // Given
        val expected = emptyList<Option>()

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Closed), at = Square(5, 5)).doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door broken down is offered nothing`() {
        // Given
        val expected = emptyList<Option>()

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Closed), hp = 0).doorsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player down at 0 hit points is offered nothing`() {
        // Given
        val down = thePlayer(SRD_FIGHTER).copy(hp = 0)
        val fight = theFighterAtTheDoor(aDoor(MapObject.Door.Closed), fighter = down)
        val expected = emptyList<TurnChoice.Door>()

        // When
        val actual = fight.actors.getValue(ActorId.PLAYER).doors(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally beside the door is offered nothing, as the rules play it`() {
        // Given
        val fight = theFighterAtTheDoor(aDoor(MapObject.Door.Closed), at = Square(9, 9), others = arrayOf(anAlly() to Square(6, 4)))
        val expected = emptyList<TurnChoice.Door>()

        // When
        val actual = fight.actors.getValue(ALLY).doors(fight)

        // Then
        assertEquals(expected, actual)
    }
}
