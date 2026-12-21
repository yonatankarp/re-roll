package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.Raise
import com.yonatankarp.reroll.run.fixtures.Tally
import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.aRunInTheCasino
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.caravan
import com.yonatankarp.reroll.run.fixtures.cashIn
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.gainLuck
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.fixtures.theCargo
import com.yonatankarp.reroll.run.fixtures.theGuard
import com.yonatankarp.reroll.run.fixtures.theWeather
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

private val MARKED = Occurrence.Own(Marked)

// The rule system's own decisions, which it asks for by its own rules: whenever its own frame is not on top of the
// run, it is asked before anything else is done. The croupier asks the player to cash in once it has marked enough.
class SettleSystemDecisionTest {
    // One mark is enough: the first bet makes it, and the run stops before the second bet's frame runs.
    @Test
    fun `the rule system is asked for a decision of its own before the story does anything more`() {
        // Given
        val game = Game(Croupier(onEffect = Call(listOf(MARKED)), asksFrom = 1), casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(Occurrence.Own(Marked)),
            pushed(toDo(gainLuck(2), goto("bar"))),
        ) to
            "system croupier:cash-in options cash-in"

        // When
        val actual = game.answered(floor, "bet").let { it.events to it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }

    // The mark is made with a count of two to run: both counts run before the croupier is asked to cash in.
    @Test
    fun `the rule systems own frames run before it is asked for a decision of its own`() {
        // Given
        val game = Game(
            Croupier(onEffect = Call(listOf(MARKED), listOf(Next.Run(CroupierFrame.Countdown(1)))), asksFrom = 1),
            casino,
        )
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(Occurrence.Own(Marked)),
            pushed(toDo(gainLuck(2), goto("bar"))),
            pushed(Stacked.System(CroupierFrame.Countdown(1))),
            popped,
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            popped,
        )

        // When
        val actual = game.answered(floor, "bet").events

        // Then
        assertEquals(expected, actual)
    }

    // The croupier asks from no marks on: the run stops before it so much as comes to the floor.
    @Test
    fun `a decision the rule system asks for stops an opening before its first piece of work`() {
        // Given
        val game = Game(Croupier(asksFrom = 0), casino)
        val expected = emptyList<Happened<*, *, *, *, *>>() to
            "system croupier:cash-in options cash-in"

        // When
        val actual = game.started("chips").let { it.events.drop(1) to it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }

    // Cashing in deals nothing and leaves nothing stacked: the croupier is asked before the floor is.
    @Test
    fun `a decision the rule system asks for stops the run before the scene is asked what it offers`() {
        // Given
        val game = Game(Croupier(asksFrom = 0), casino)
        val waiting = Stacked.Waiting(cashIn(Call()))
        val onTheFloor = GameState(
            RngState.fromSeed("chips:play"), listOf(waiting), casino.begin().apply(entered("floor")), Tally(0),
        )
        val expected = listOf(
            popped,
            pushed(Stacked.System(CroupierFrame.Deal(Call(listOf(), listOf())))),
            popped,
        ) to
            "system croupier:cash-in options cash-in"

        // When
        val actual = game.answered(Turn(onTheFloor, emptyList(), Pending.OfSystem(waiting.decision)), "cash-in")
            .let { it.events to it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }

    // The croupier asks from one mark on. The cash-in deals a mark, and with nothing left stacked the croupier is asked
    // again with that mark folded in, so it asks again.
    @Test
    fun `the rule system is asked for a decision of its own with the run as the work before left it`() {
        // Given
        val game = Game(Croupier(asksFrom = 1), casino)
        val waiting = Stacked.Waiting(cashIn(Call(listOf(MARKED))))
        val cashingIn = Turn<Tally, CroupierFrame, Raise, GainLuck, Marked>(
            aRunInTheCasino(stack = listOf(waiting)), emptyList(), Pending.OfSystem(waiting.decision),
        )
        val expected = listOf(
            popped,
            pushed(Stacked.System(CroupierFrame.Deal(Call(listOf(Occurrence.Own(Marked)), listOf())))),
            popped,
            system(Occurrence.Own(Marked)),
        ) to
            "system croupier:cash-in options cash-in"

        // When
        val actual = game.answered(cashingIn, "cash-in").let { it.events to it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }

    // The opening runs eleven of the story's frames and then asks the gate what it offers: twelve times asked.
    @Test
    fun `the rule system is asked for a decision of its own once before each piece of the storys work`() {
        // Given
        val system = WatchedSystem()
        val game = Game(system, caravan(variants = listOf(theCargo(), theWeather(), theGuard()), riders = true))
        val expected = 12

        // When
        val actual = game.started("oasis").let { system.decisionsAsked }

        // Then
        assertEquals(expected, actual)
    }

    // The answer to the road is checked against the decision the run waits on, which asks the system once. The missed
    // look at the treeline then runs the story's frames and the d6 system's rounds, and asks the fight what it offers:
    // the system is asked before each of the story's frames and before the offer, never with a round on top.
    @Test
    fun `the rule system is never asked for a decision of its own while its own frame is on top`() {
        // Given
        val road = Game(D6System, goblinAmbush).started("road")
        val system = WatchedSystem()
        val expected = 11

        // When
        val actual = Game(system, goblinAmbush).answered(road, "0").let { system.decisionsAsked }

        // Then
        assertEquals(expected, actual)
    }
}
