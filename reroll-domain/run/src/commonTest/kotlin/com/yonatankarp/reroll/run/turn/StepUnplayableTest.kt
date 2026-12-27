package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.Raise
import com.yonatankarp.reroll.run.fixtures.Tally
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.cashIn
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A run taken up from a damaged save may wait on a decision that offers what its rules cannot play. The answer is
// refused in the rules' words, and nothing happens, rather than the rules' refusal escaping to whoever answered, whether
// they refuse the answering or a frame it stacks as the run settles. Only a Refusal is theirs: anything else is a fault.
class StepUnplayableTest {
    private val goblins = Game(D6System, goblinAmbush)

    /** The goblins' cost waiting on top, as d6 offers it. */
    private fun aCost() = goblins.answered(goblins.started("ambush"), "0").state

    /** The goblins' cost waiting on top, offering besides d6's own costs one that d6 has none of. */
    private fun aCostOffering(option: String) = aCost().let { cost ->
        val offering = cost.stack.map { stacked ->
            when (stacked) {
                is Stacked.Waiting -> Stacked.Waiting(
                    stacked.decision.let { Decision(it.id, it.actor, it.prompt, it.options + Option(Option.Id(option), option), it.resume) },
                )
                is Stacked.Story, is Stacked.System -> stacked
            }
        }
        GameState(cost.dice, offering, cost.story, cost.system)
    }

    @Test
    fun `an answer offered that the rules cannot play is refused in their words`() {
        // Given
        val expected = Step.Refused.Unplayable("Not a cost: giveUp")

        // When
        val actual = goblins.step(aCostOffering("giveUp"), Input.Answer("d6:cost:roadside:d6-base:foe/goblin", Option.Id("giveUp")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the costs the rules know are played where one more is offered as where none is`() {
        // Given
        val answer = Input.Answer("d6:cost:roadside:d6-base:foe/goblin", Option.Id("takeTime"))
        val expected = goblins.step(aCost(), answer).played()

        // When
        val actual = goblins.step(aCostOffering("giveUp"), answer).played()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a broken require the rules throw when handed an answer is a fault and escapes`() {
        // Given
        val jammed = croupierOnTheFloor(Stacked.Waiting(cashIn(Call(), jams = true)))
        val expected = "The croupier's wheel jams"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Game(Croupier(), casino).step(jammed, Input.Answer("croupier:cash-in", Option.Id("cash-in")))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frame the answer stacks that the rules refuse as the run settles is refused in their words`() {
        // Given
        val refusing = Game(Croupier(refusesDeals = "No such table"), casino)
        val cashingIn = croupierOnTheFloor(Stacked.Waiting(cashIn(Call())))
        val expected = Step.Refused.Unplayable("No such table")

        // When
        val actual = refusing.step(cashingIn, Input.Answer("croupier:cash-in", Option.Id("cash-in")))

        // Then
        assertEquals(expected, actual)
    }

    // The cash-in is taken off and the deal makes no call, so the run goes on into a scene the casino does not have.
    @Test
    fun `a scene the adventure refuses as the run settles after an answer is refused in its words`() {
        // Given
        val croupier = Game(Croupier(), casino)
        val toNowhere = croupierOnTheFloor(enterScene("nowhere"), Stacked.Waiting(cashIn(Call())))
        val expected = Step.Refused.Unplayable("Unknown scene nowhere")

        // When
        val actual = croupier.step(toNowhere, Input.Answer("croupier:cash-in", Option.Id("cash-in")))

        // Then
        assertEquals(expected, actual)
    }

    // The deal tells a mark, and folding it breaks a plain `require` of the croupier's: a fault, never its refusal.
    @Test
    fun `a rule broken while the run settles after an answer is a fault and escapes`() {
        // Given
        val snapping = Game(Croupier(chalkSnaps = true), casino)
        val marking = croupierOnTheFloor(Stacked.Waiting(cashIn(Call(listOf(Occurrence.Own(Marked))))))
        val expected = "The croupier's chalk snaps"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            snapping.step(marking, Input.Answer("croupier:cash-in", Option.Id("cash-in")))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}

/** The casino's floor, entered, with [stacked] on the run's stack, the last on top, and no mark made. */
private fun croupierOnTheFloor(vararg stacked: Stacked<CroupierFrame, Raise, GainLuck>) =
    GameState(RngState.fromSeed("chips:play"), stacked.toList(), casino.begin().apply(entered("floor")), Tally(0))

/** What a step came to: where it left the run and the events that brought it there, or the refusal itself. */
private fun Step<*, *, *, *, *>.played(): Any = when (this) {
    is Step.Taken -> turn.state to turn.events
    is Step.Refused -> this
}
