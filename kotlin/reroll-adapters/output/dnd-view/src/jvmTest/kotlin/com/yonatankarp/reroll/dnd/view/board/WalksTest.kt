package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.anEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand walking on ground set up by hand, from the turn itself or once asked where to: the squares that answer,
// each with its cost, the way there and its share of Hollis's 30 feet, and the walks that give a goblin an Opportunity
// Attack.

private val ON_THE_TURN = TurnOf(ActorId.PLAYER, listOf(TurnChoice.Move(30), TurnChoice.Pass))

/** The board of [state] while [resume] asks Hollis. */
private fun theBoardWhile(resume: DndResume, state: DndState, options: List<Option>): Combat? =
    THE_VIEW.combat(Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:test", ActorId.PLAYER, "Asked", options, resume)), state)

private fun theTurnsBoard(state: DndState, turn: TurnOf = ON_THE_TURN): Combat.Board? =
    theBoardWhile(turn, state, turn.choices.map { it.option })?.board

/** Hollis on 0,0 of a corridor six squares long, a goblin warrior at its far end. */
private val THE_CORRIDOR = aFightOn(groundOf(listOf("......")), HOLLIS to Square(0, 0), aGoblin() to Square(5, 0))

/** Hollis on 0,0 of a room five squares by two, beside a goblin warrior on 1,1, its turn (or the goblin's, [goblinsTurn]). */
private fun besideAGoblin(goblinsTurn: Boolean = false): DndState {
    val ground = groundOf(listOf(".....", "....."))
    return if (goblinsTurn) aFightOn(ground, aGoblin() to Square(1, 1), HOLLIS to Square(0, 0))
    else aFightOn(ground, HOLLIS to Square(0, 0), aGoblin() to Square(1, 1))
}

private fun squares(vararg xy: Pair<Int, Int>) = xy.map { (x, y) -> Combat.Square(x, y) }

class WalksTest {
    @Test
    fun `on the turn, a square two along answers move then itself, costs 10 feet walked through the square between, a third of the turn's movement`() {
        // Given
        val expected = Combat.Board.Spot(
            Combat.Square(2, 0), listOf(Option.Id("move"), Option.Id("2,0")), "10 ft", "10 ft", squares(1 to 0, 2 to 0), spends = 1f / 3,
        )

        // When
        val actual = theTurnsBoard(THE_CORRIDOR)?.spots.orEmpty().first { it.square == Combat.Square(2, 0) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the turn, the squares to walk to come in reading order, none where someone stands`() {
        // Given
        val expected = squares(1 to 0, 2 to 0, 3 to 0, 4 to 0)

        // When
        val actual = theTurnsBoard(THE_CORRIDOR)?.spots.orEmpty().map { it.square }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn that offers no move has no squares to walk to`() {
        // Given
        val expected = emptyList<Combat.Board.Spot>()

        // When
        val actual = theTurnsBoard(THE_CORRIDOR, TurnOf(ActorId.PLAYER, listOf(TurnChoice.Pass)))?.spots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking out of a goblin's reach is risky, said to give an opportunity attack, and staying in it is not`() {
        // Given
        val expected = squares(3 to 0, 4 to 0, 3 to 1, 4 to 1).toSet() to "15 ft, gives an Opportunity Attack"

        // When
        val board = theTurnsBoard(besideAGoblin())
        val actual = board?.risky to board?.spots.orEmpty().first { it.square == Combat.Square(3, 0) }.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk that stays in a goblin's reach is said by its feet alone`() {
        // Given
        val expected = "5 ft"

        // When
        val actual = theTurnsBoard(besideAGoblin())?.spots.orEmpty().first { it.square == Combat.Square(1, 0) }.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the goblin's turn no square is risky for hollis`() {
        // Given
        val expected = emptySet<Combat.Square>()

        // When
        val actual = theFightAt(besideAGoblin(goblinsTurn = true))?.board?.risky

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where to walk, a square spends its share of the turn's movement`() {
        // Given
        val walk = Walk(requireNotNull(Terrain.Reach.parse(Square(3, 0), 15, listOf(Square(1, 0), Square(2, 0), Square(3, 0)))), emptyList())
        val asked = MoveTo(ActorId.PLAYER, listOf(walk))
        val expected = 0.5f

        // When
        val actual = theBoardWhile(asked, THE_CORRIDOR, asked.options)?.board?.spots?.single()?.spends

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where to walk once hollis has walked 10 feet, a walk spends its share of the turn's whole 30 feet, not of what is left`() {
        // Given
        val walked = THE_CORRIDOR.after(listOf(Occurrence.Own(DndEvent.Moved(ActorId.PLAYER, Square(2, 0), 10))))
        val walk = Walk(requireNotNull(Terrain.Reach.parse(Square(4, 0), 10, listOf(Square(3, 0), Square(4, 0)))), emptyList())
        val asked = MoveTo(ActorId.PLAYER, listOf(walk))
        val expected = 1f / 3

        // When
        val actual = theBoardWhile(asked, walked, asked.options)?.board?.spots?.single()?.spends

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking out of the reach of a goblin hidden from the party is not shown risky, and said by its feet alone`() {
        // Given
        val hidden = aGoblin(effects = listOf(anEffect("tactic:hide", ActiveEffect.What.Hidden(Dc.of(30)))))
        val room = Picture.of("room.webp", Picture.Crop(0, 0, 500, 200), 5, 2)
        val unseen = aFightOn(groundOf(listOf(".....", ".....")), HOLLIS to Square(0, 0), hidden to Square(1, 1), picture = room)
        val expected = emptySet<Combat.Square>() to "15 ft"

        // When
        val board = theTurnsBoard(unseen)
        val actual = board?.risky to board?.spots.orEmpty().first { it.square == Combat.Square(3, 0) }.said

        // Then
        assertEquals(expected, actual)
    }
}
