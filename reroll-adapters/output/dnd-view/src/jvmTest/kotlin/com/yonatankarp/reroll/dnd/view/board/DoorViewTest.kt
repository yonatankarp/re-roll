package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Combat.Board.Ground.Kind
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.view.choice.drawn
import com.yonatankarp.reroll.dnd.view.choice.wordsFor
import com.yonatankarp.reroll.dnd.view.theRoadsideWith
import com.yonatankarp.reroll.dnd.view.told
import kotlin.test.Test
import kotlin.test.assertEquals

// A gate at the roadside, two squares across on 3,3 and 4,3, named by its map, as the player sees it and what it does.

private fun aGate(standing: MapObject.Door) = MapObject(
    MapObject.Id("gate"), setOf(Square(3, 3), Square(4, 3)), 15, 18, emptySet(), emptySet(), emptySet(), null, true,
    name = "the gate", door = standing,
)

private fun theGatesGround(standing: MapObject.Door, hp: Int = 18): List<Combat.Board.Ground> =
    theFightAt(theRoadsideWith(aGate(standing), hp))?.board?.ground.orEmpty().filter { it.square.y == 3 && it.square.x in 3..4 }

private fun theGate(kind: Kind) = listOf(Combat.Board.Ground(Combat.Square(3, 3), kind), Combat.Board.Ground(Combat.Square(4, 3), kind))

class DoorViewTest {
    @Test
    fun `a shut door is shown closed on its squares`() {
        // Given
        val expected = theGate(Kind.ClosedDoor)

        // When
        val actual = theGatesGround(MapObject.Door.Closed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open door is shown open on its squares`() {
        // Given
        val expected = theGate(Kind.OpenDoor)

        // When
        val actual = theGatesGround(MapObject.Door.Open)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a locked door is shown locked on its squares`() {
        // Given
        val expected = theGate(Kind.LockedDoor)

        // When
        val actual = theGatesGround(MapObject.Door.Locked)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a broken door is not shown as a door`() {
        // Given
        val expected = emptyList<Combat.Board.Ground>()

        // When
        val actual = theGatesGround(MapObject.Door.Closed, hp = 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `forcing a door names the door and not the dc it is forced at`() {
        // Given
        val gate = aGate(MapObject.Door.Locked)
        val expected = "Force the gate"

        // When
        val actual = wordsFor(TurnChoice.Door(gate.id, TurnChoice.Door.How.Force), theRoadsideWith(gate))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opening and shutting a door name the door`() {
        // Given
        val gate = aGate(MapObject.Door.Closed)
        val expected = listOf("Open the gate", "Close the gate")

        // When
        val actual = listOf(TurnChoice.Door.How.Open, TurnChoice.Door.How.Close).map { wordsFor(TurnChoice.Door(gate.id, it), theRoadsideWith(gate)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `forcing a door goes with the actions, opening one with the rest`() {
        // Given
        val gate = aGate(MapObject.Door.Locked)
        val smash = TurnChoice.Smash(KnownAction.Id.Wielded(srdItem("longsword")), gate.id)
        val expected = listOf(
            "Attacks" to listOf(smash.option.id.value), "Actions" to listOf("door:force|gate"), "Other" to listOf("door:open|gate"),
        )

        // When
        val actual = drawn(
            smash, TurnChoice.Door(gate.id, TurnChoice.Door.How.Force), TurnChoice.Door(gate.id, TurnChoice.Door.How.Open),
            state = theRoadsideWith(gate),
        ).map { group -> group.title to group.choices.map { it.option.value } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door opening and shutting is told by its name`() {
        // Given
        val gate = aGate(MapObject.Door.Closed)
        val expected = listOf("The gate opens.", "The gate shuts.")

        // When
        val actual = listOf(MapObject.Door.Open, MapObject.Door.Closed).map { told(DndEvent.DoorChanged(gate.id, it), theRoadsideWith(gate)) }

        // Then
        assertEquals(expected, actual)
    }
}
