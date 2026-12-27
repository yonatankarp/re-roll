package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.FightReads
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand on 3,5 of open ground, 10 feet from a goblin warrior on 5,4: the safe way to 7,4 goes round the goblin's
// reach for 25 feet, the shorter way past it costs 20 and gives it an Opportunity Attack (#416). The board marks the
// shorter way beside the safe one, and the option list offers it right after it, in words.

private val ON_THE_TURN = TurnOf(ActorId.PLAYER, listOf(TurnChoice.Move(30), TurnChoice.Pass))

private val THE_GOBLINS_REACH = aFightOn(groundOf(List(9) { "........." }), HOLLIS to Square(3, 5), aGoblin() to Square(5, 4))

private fun pending(resume: DndResume, options: List<Option>) =
    Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:test", ActorId.PLAYER, "Asked", options, resume))

/** Asked where Hollis walks, as the rules ask it. */
private fun whereTo(state: DndState): MoveTo =
    MoveTo(ActorId.PLAYER, FightReads.of(SRD_RULEBOOK).squaresToMove(state, state.actors.getValue(ActorId.PLAYER)))

private fun theSpotAt(x: Int, y: Int, resume: DndResume, options: List<Option>): Combat.Board.Spot =
    THE_VIEW.combat(pending(resume, options), THE_GOBLINS_REACH)?.board?.spots.orEmpty().single { it.square == Combat.Square(x, y) }

class ShorterWaysTest {
    @Test
    fun `on the turn, a square with a shorter way is said by its safer way, and its shorter way answers move then the shorter way`() {
        // Given
        val expected = listOf(
            "25 ft, the safer way", "move", "7,4,shorter", "20 ft, the shorter way, gives an Opportunity Attack", "20 ft", "1", "7,4",
        )

        // When
        val spot = theSpotAt(7, 4, ON_THE_TURN, ON_THE_TURN.choices.map { it.option })
        val shorter = checkNotNull(spot.shorter)
        val actual = listOf(
            spot.said, shorter.answers[0].value, shorter.answers[1].value, shorter.said, shorter.cost, "${shorter.provokes}",
            shorter.route.last().let { "${it.x},${it.y}" },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the turn, the shorter way spends its own share of the turn's movement, along a route other than the safe one`() {
        // Given
        val expected = 2f / 3 to true

        // When
        val spot = theSpotAt(7, 4, ON_THE_TURN, ON_THE_TURN.choices.map { it.option })
        val actual = spot.shorter?.spends to (spot.shorter?.route != spot.route)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square with one way to it has no shorter way and keeps its words`() {
        // Given
        val expected = "5 ft" to null

        // When
        val spot = theSpotAt(3, 4, ON_THE_TURN, ON_THE_TURN.choices.map { it.option })
        val actual = spot.said to spot.shorter

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where to walk, the list offers the shorter way right after the safer one, in words`() {
        // Given
        val asked = whereTo(THE_GOBLINS_REACH)
        val expected = listOf("H5 (25 ft, the safer way)", "H5 (20 ft, the shorter way, gives an Opportunity Attack)")

        // When
        val labels = THE_VIEW.choices(pending(asked, asked.options), THE_GOBLINS_REACH).flatMap { it.choices }
        val at = labels.indexOfFirst { it.option == Option.Id("7,4") }
        val actual = labels.subList(at, at + 2).map { it.label }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where to walk, the square's shorter way answers its own option and is said as the list says it`() {
        // Given
        val asked = whereTo(THE_GOBLINS_REACH)
        val expected = listOf(Option.Id("7,4,shorter")) to "H5 (20 ft, the shorter way, gives an Opportunity Attack)"

        // When
        val shorter = checkNotNull(theSpotAt(7, 4, asked, asked.options).shorter)
        val actual = shorter.answers to shorter.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way is no square of its own on the board`() {
        // Given
        val asked = whereTo(THE_GOBLINS_REACH)
        val expected = 1

        // When
        val actual = THE_VIEW.combat(pending(asked, asked.options), THE_GOBLINS_REACH)?.board?.spots.orEmpty()
            .count { it.square == Combat.Square(7, 4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where to walk, a square is drawn along its own safe way, as on the turn, not along its shorter way`() {
        // Given
        val asked = whereTo(THE_GOBLINS_REACH)
        val onTheTurn = theSpotAt(7, 4, ON_THE_TURN, ON_THE_TURN.choices.map { it.option })
        val expected = onTheTurn.route to true

        // When
        val spot = theSpotAt(7, 4, asked, asked.options)
        val actual = spot.route to (spot.route != spot.shorter?.route)

        // Then
        assertEquals(expected, actual)
    }
}
