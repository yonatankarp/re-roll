package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.Raise
import com.yonatankarp.reroll.run.fixtures.Tally
import com.yonatankarp.reroll.run.fixtures.adventureEnded
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.cashIn
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The croupier's cash-in, which deals a count down from [left] once answered, waiting in the casino's [scene]. */
private fun cashingInOnTheFloor(
    left: Int,
    scene: String = "floor",
): Turn<Tally, CroupierFrame, Raise, GainLuck, Marked> {
    val waiting = Stacked.Waiting(cashIn(Call(next = listOf(Next.Run(CroupierFrame.Countdown(left))))))
    val onTheFloor = GameState(
        RngState.fromSeed("chips:play"), listOf(waiting), casino.begin().apply(entered(scene)), Tally(0),
    )
    return Turn(onTheFloor, emptyList(), Pending.OfSystem(waiting.decision))
}

// Where a run stops: a story that has ended, a scene with nothing to offer, and the most work one step may do.
class SettleStopsTest {
    private val game = Game(Croupier(), casino)

    @Test
    fun `a scene with no choices ends the adventure`() {
        // Given
        val bar = game.answered(game.started("chips"), "bet")
        val expected = listOf(
            pushed(resolveChoice("bar", "1")),
            popped,
            pushed(toDo(goto("street"))),
            popped,
            pushed(enterScene("street")),
            popped,
            story(entered("street")),
            pushed(DIRECTOR),
            popped,
            story(adventureEnded(EndReason.Ending)),
        ) to
            "none"

        // When
        val actual = game.answered(bar, "1").let { it.events to it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }

    // With no marks, the safe is closed to the party, and the vault offers nothing.
    @Test
    fun `a scene whose every choice is closed ends the adventure at a dead end`() {
        // Given
        val bar = game.answered(game.started("chips"), "bet")
        val expected = listOf(
            pushed(resolveChoice("bar", "2")),
            popped,
            pushed(toDo(goto("vault"))),
            popped,
            pushed(enterScene("vault")),
            popped,
            story(entered("vault")),
            pushed(DIRECTOR),
            popped,
            story(adventureEnded(EndReason.DeadEnd)),
        ) to
            "none"

        // When
        val actual = game.answered(bar, "2").let { it.events to it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }

    // The party has left for the street and the adventure is over, though a return to the bar was still stacked. What
    // brought the run there is all that happened, in the order it happened.
    @Test
    fun `a run whose story has ended settles to nothing more than what brought it there`() {
        // Given
        val over = casino.begin().apply(entered("street")).apply(adventureEnded(EndReason.Ending))
        val state = GameState(RngState.fromSeed("chips:play"), listOf(enterScene("bar")), over, Tally(0))
        val broughtThere = listOf(story(entered("street")), story(adventureEnded(EndReason.Ending)))
        val expected = Triple(state, broughtThere, null)

        // When
        val actual = game.settle(state, broughtThere).let { Triple(it.state, it.events, it.pending) }

        // Then
        assertEquals(expected, actual)
    }

    // The deal is one piece of work, a count down from 9,997 is 9,998 more and asking the floor what it offers is the
    // last: ten thousand pieces, the most one step may do. Each count is taken off and asks for the next, after the
    // answer took the cash-in off and put the deal on.
    @Test
    fun `a run settles in as many pieces of work as the limit allows`() {
        // Given
        val expected = 19_999 to "scene scene:floor options bet,dice,brawl"

        // When
        val actual = game.answered(cashingInOnTheFloor(9_997), "cash-in").let { it.events.size to it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that needs one piece of work more than the limit is stopped as looping`() {
        // Given
        val expected = "The game did not settle within 10000 steps. A handler is probably looping."

        // When
        val actual =
            assertFailsWith<IllegalStateException> { game.answered(cashingInOnTheFloor(9_998), "cash-in") }.message

        // Then
        assertEquals(expected, actual)
    }

    // On the street the last piece of work the limit allows is the one that ends the adventure, and the run is still
    // stopped: the end is looked for only before a piece of work.
    @Test
    fun `a run whose end is the last piece of work the limit allows is stopped as looping`() {
        // Given
        val expected = "The game did not settle within 10000 steps. A handler is probably looping."

        // When
        val actual = assertFailsWith<IllegalStateException> {
            game.answered(cashingInOnTheFloor(9_997, scene = "street"), "cash-in")
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
