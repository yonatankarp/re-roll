package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The fighter (Strength (Athletics) +5) opening, shutting and forcing the door on 5,3 in the wall across row 3, and
// what the wall then lets through: a walk to 5,2 beyond it, and the fighter's sight of the goblin on 5,1.

/** The mark opening or shutting a door leaves on the fighter's turn. */
private val DOOR_HANDLED = Occurrence.Own(DndEvent.OncePerTurnUsed(ActorId.PLAYER, Actor.TurnMark.of("door")))

private fun stood(to: MapObject.Door): Occurrence<DndEvent> = Occurrence.Own(DndEvent.DoorChanged(THE_DOOR, to))

/** The fighter's Strength (Athletics) check against DC 15, rolled [natural] for a [total]. */
private fun forcing(natural: Int, total: Int): Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.RollReported(
        ActorId.PLAYER, face(natural), total,
        DndEvent.RollReported.Against.Check(Dc.of(15), DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Athletics)),
    ),
)

private val THE_ACTION: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action))

/** The rules' own events of what the fighter did, the turn's passing left out. */
private fun Played.done(): List<Occurrence<DndEvent>> = events.filter { it is Occurrence.Own && it.event !is DndEvent.TurnAdvanced }

/** Whether the fighter can walk to 5,2, beyond the wall, in this fight. */
private val DndState.beyondInReach: Boolean get() = walkTo(Square(5, 2)) != null

/** Whether the fighter on 5,4 has a line of sight to the goblin on 5,1. */
private val DndState.goblinInSight: Boolean get() = Square(5, 1) in requireNotNull(combat).terrain.lineOfSight(Square(5, 4))

/** How the door stands on the fight's map now. */
private val DndState.doorStanding: MapObject.Door? get() = requireNotNull(combat).thing(THE_DOOR)?.door

/** What comes after the player does [how] with the door, on d20s showing [faces]. */
private fun DndState.takingTheDoor(how: TurnChoice.Door.How, vararg faces: Int): List<Next<DndFrame, DndResume>> =
    ARENA_RULES.runFrame(DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Door(THE_DOOR, how)), this, ScriptedDice(faces.toList())).next

class DoorUsedTest {
    @Test
    fun `opening a shut door marks the turn and opens it`() {
        // Given
        val expected = listOf(DOOR_HANDLED, stood(MapObject.Door.Open))

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Closed)).doorUsed(TurnChoice.Door.How.Open).done()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door opened stands open on the fight's map`() {
        // Given
        val expected = MapObject.Door.Open

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Closed)).doorUsed(TurnChoice.Door.How.Open).state.doorStanding

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shut door keeps the fighter from walking beyond it`() {
        // Given
        val expected = false

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Closed)).beyondInReach

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opened door lets the fighter walk through it`() {
        // Given
        val expected = true

        // When
        val actual = theFighterAtTheDoor(aDoor(MapObject.Door.Closed)).doorUsed(TurnChoice.Door.How.Open).state.beyondInReach

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opened door lets the fighter see through it`() {
        // Given
        val expected = true to false

        // When
        val shut = theFighterAtTheDoor(aDoor(MapObject.Door.Closed))
        val actual = shut.doorUsed(TurnChoice.Door.How.Open).state.goblinInSight to shut.goblinInSight

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shutting an open door marks the turn and walls the doorway again`() {
        // Given
        val expected = listOf(DOOR_HANDLED, stood(MapObject.Door.Closed)) to Pair(false, false)

        // When
        val played = theFighterAtTheDoor(aDoor(MapObject.Door.Open)).doorUsed(TurnChoice.Door.How.Close)
        val actual = played.done() to Pair(played.state.beyondInReach, played.state.goblinInSight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door is not shut on someone standing in the doorway`() {
        // Given
        val fight = theFighterAtTheDoor(aDoor(MapObject.Door.Open), at = THE_DOORWAY)
        val expected = "A door is not shut on someone standing in the doorway"

        // When
        val actual = assertFailsWith<Refusal> { fight.apply(DndEvent.DoorChanged(THE_DOOR, MapObject.Door.Closed)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door is not changed to how it already stands`() {
        // Given
        val fight = theFighterAtTheDoor(aDoor(MapObject.Door.Open))
        val expected = "Only a door still standing on the fight's map opens or shuts, and only to change"

        // When
        val actual = assertFailsWith<Refusal> { fight.apply(DndEvent.DoorChanged(THE_DOOR, MapObject.Door.Open)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object that is no door neither opens nor shuts`() {
        // Given
        val fight = theFighterBeside(aCrate(fills = true))
        val expected = "Only a door still standing on the fight's map opens or shuts, and only to change"

        // When
        val actual = assertFailsWith<Refusal> { fight.apply(DndEvent.DoorChanged(THE_CRATE, MapObject.Door.Open)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a broken door neither opens nor shuts`() {
        // Given
        val fight = theFighterAtTheDoor(aDoor(MapObject.Door.Closed), hp = 0)
        val expected = "Only a door still standing on the fight's map opens or shuts, and only to change"

        // When
        val actual = assertFailsWith<Refusal> { fight.apply(DndEvent.DoorChanged(THE_DOOR, MapObject.Door.Open)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `forcing a door ends the action, checking first whether the fight is over`() {
        // Given
        val fight = theFighterAtTheDoor(aDoor(MapObject.Door.Locked, forceDc = 15))
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(ActorId.PLAYER)))

        // When
        val actual = fight.takingTheDoor(TurnChoice.Door.How.Force, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opening a door leaves the action to come`() {
        // Given
        val fight = theFighterAtTheDoor(aDoor(MapObject.Door.Closed))
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = fight.takingTheDoor(TurnChoice.Door.How.Open)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `forcing a locked door meeting its dc spends the action and opens it`() {
        // Given
        val expected = listOf(THE_ACTION, forcing(10, 15), stood(MapObject.Door.Open)) to true

        // When
        val played = theFighterAtTheDoor(aDoor(MapObject.Door.Locked, forceDc = 15)).doorUsed(TurnChoice.Door.How.Force, 10)
        val actual = played.done() to played.state.beyondInReach

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `forcing a locked door short of its dc leaves it shut`() {
        // Given
        val expected = listOf(THE_ACTION, forcing(9, 14)) to false

        // When
        val played = theFighterAtTheDoor(aDoor(MapObject.Door.Locked, forceDc = 15)).doorUsed(TurnChoice.Door.How.Force, 9)
        val actual = played.done() to played.state.beyondInReach

        // Then
        assertEquals(expected, actual)
    }
}
