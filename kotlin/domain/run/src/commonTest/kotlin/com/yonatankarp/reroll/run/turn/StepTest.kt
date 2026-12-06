package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.aRunInTheCasino
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.cashIn
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

private val MARKED = Occurrence.Own(Marked)

/** The turn [step] took, as its events and the decision it stopped on, or what refused it. */
private fun taken(step: Step<*, *, *, *, *>): Any = when (step) {
    is Step.Taken -> step.turn.events to step.turn.pending.shown()
    is Step.Refused -> step
}

// An answer the run takes: the decision's own frame for it goes on top, over the decision taken off where it waited on
// top, and the run settles from there. The croupier's cash-in deals what it holds.
class StepTest {
    @Test
    fun `a choice without an id is answered by its place`() {
        // Given
        val game = Game(Croupier(), casino)
        val bar = game.answered(game.started("chips"), "bet")
        val expected = listOf(
            pushed(resolveChoice("bar", "0")),
            popped,
            pushed(toDo(goto("floor"))),
            popped,
            pushed(enterScene("floor")),
            popped,
            story(entered("floor")),
            pushed(DIRECTOR),
            popped,
        ) to "scene scene:floor options bet,dice,brawl"

        // When
        val actual = taken(game.step(bar.state, Input.Answer("scene:bar", Option.Id("0"))))

        // Then
        assertEquals(expected, actual)
    }

    // The cash-in deals a mark: the run comes back to the floor, which asks the croupier whether it holds.
    @Test
    fun `the rule systems decision waiting on top is taken off and its frame put on`() {
        // Given
        val game = Game(Croupier(), casino)
        val dealt = cashIn(Call(listOf(MARKED)))
        val expected = listOf(
            popped,
            pushed(Stacked.System(CroupierFrame.Deal(Call(listOf(MARKED))))),
            popped,
            system(MARKED),
        ) to "scene scene:floor options bet,dice,brawl"

        // When
        val actual = taken(
            game.step(aRunInTheCasino(stack = listOf(Stacked.Waiting(dealt))), Input.Answer("croupier:cash-in", Option.Id("cash-in"))),
        )

        // Then
        assertEquals(expected, actual)
    }

    // The croupier asks once it has marked the first bet, with the second bet still to do on top: nothing waited there
    // to take off. The deal marks nothing, and the croupier asks again.
    @Test
    fun `a decision the rule system asks for by its own rules is answered over the storys frame`() {
        // Given
        val game = Game(Croupier(onEffect = Call(listOf(MARKED)), asksFrom = 1), casino)
        val betweenTheBets = game.answered(game.started("chips"), "bet")
        val expected = listOf(
            pushed(Stacked.System(CroupierFrame.Deal(Call()))),
            popped,
        ) to "system croupier:cash-in options cash-in"

        // When
        val actual = taken(game.step(betweenTheBets.state, Input.Answer("croupier:cash-in", Option.Id("cash-in"))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision the rule system asks for by its own rules is answered onto an empty stack`() {
        // Given
        val game = Game(Croupier(asksFrom = 0), casino)
        val expected = listOf(
            pushed(Stacked.System(CroupierFrame.Deal(Call()))),
            popped,
        ) to "system croupier:cash-in options cash-in"

        // When
        val actual = taken(game.step(aRunInTheCasino(), Input.Answer("croupier:cash-in", Option.Id("cash-in"))))

        // Then
        assertEquals(expected, actual)
    }
}
