package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Asked
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.Tally
import com.yonatankarp.reroll.run.fixtures.aRunInTheCasino
import com.yonatankarp.reroll.run.fixtures.adventureEnded
import com.yonatankarp.reroll.run.fixtures.cashIn
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.gainLuck
import com.yonatankarp.reroll.run.fixtures.inTheCasino
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

private val ASKING_TO_CASH_IN = Pending.OfSystem(cashIn(Call()))

// The decision a run waits on, read off where it stands, and what the rule system is asked to find it: how many times
// the croupier is asked for a decision of its own (from no marks on, it asks the player to cash in) and what it is
// asked whether it holds when a scene is asked what it offers.
class WaitingTest {
    @Test
    fun `a run whose story has ended waits on nothing and asks the rule system nothing`() {
        // Given
        val croupier = Croupier(asksFrom = 0)
        val over = aRunInTheCasino(
            stack = listOf(Stacked.Waiting(cashIn(Call()))),
            story = inTheCasino("street").apply(adventureEnded(EndReason.Ending)),
        )
        val expected = null to emptyList<Tally>()

        // When
        val actual = Game(croupier, casino).pending(over) to croupier.decided

        // Then
        assertEquals(expected, actual)
    }

    // The wait on top deals a mark once answered; the croupier would ask for one that deals nothing.
    @Test
    fun `a run waits on the rule systems decision on top and does not ask it for another`() {
        // Given
        val croupier = Croupier(asksFrom = 0)
        val waiting = cashIn(Call(listOf(Occurrence.Own(Marked))))
        val run = aRunInTheCasino(stack = listOf(Stacked.System(CroupierFrame.Countdown(0)), Stacked.Waiting(waiting)))
        val expected = Pending.OfSystem(waiting) to emptyList<Tally>()

        // When
        val actual = Game(croupier, casino).pending(run) to croupier.decided

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with the rule systems own frame on top waits on nothing and asks the rule system nothing`() {
        // Given
        val croupier = Croupier(asksFrom = 0)
        val run = aRunInTheCasino(stack = listOf(Stacked.System(CroupierFrame.Countdown(0))))
        val expected = null to emptyList<Tally>()

        // When
        val actual = Game(croupier, casino).pending(run) to croupier.decided

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with the storys frame on top waits on a decision the rule system asks for once`() {
        // Given
        val croupier = Croupier(asksFrom = 0)
        val run = aRunInTheCasino(stack = listOf(toDo(gainLuck(1))))
        val expected = ASKING_TO_CASH_IN to listOf(Tally(0))

        // When
        val actual = Game(croupier, casino).pending(run) to croupier.decided

        // Then
        assertEquals(expected, actual)
    }

    // The story's frame has yet to run, so the scene is not asked what it offers.
    @Test
    fun `a run with the storys frame on top and nothing asked for waits on nothing`() {
        // Given
        val croupier = Croupier()
        val run = aRunInTheCasino(stack = listOf(toDo(gainLuck(1))))
        val expected = Triple(null, listOf(Tally(0)), emptyList<Asked>())

        // When
        val actual = Triple(Game(croupier, casino).pending(run), croupier.decided, croupier.asked)

        // Then
        assertEquals(expected, actual)
    }

    // The floor holds a back room behind two marks, which the scene would ask about.
    @Test
    fun `a run with nothing on top waits on a decision the rule system asks for and the scene is not asked`() {
        // Given
        val croupier = Croupier(asksFrom = 0)
        val run = aRunInTheCasino()
        val expected = Triple(ASKING_TO_CASH_IN, listOf(Tally(0)), emptyList<Asked>())

        // When
        val actual = Triple(Game(croupier, casino).pending(run), croupier.decided, croupier.asked)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with nothing on top and nothing asked for waits on what the scene offers`() {
        // Given
        val croupier = Croupier()
        val run = aRunInTheCasino()
        val expected =
            Triple("scene scene:floor options bet,dice,brawl", listOf(Tally(0)), listOf(Asked(HasLuck(2), Tally(0))))

        // When
        val actual = Triple(Game(croupier, casino).pending(run).shown(), croupier.decided, croupier.asked)

        // Then
        assertEquals(expected, actual)
    }

    // Two marks open the back room.
    @Test
    fun `the scene asks the rule system about its choices with the run as it stands`() {
        // Given
        val croupier = Croupier()
        val run = aRunInTheCasino(tally = Tally(2))
        val expected = "scene scene:floor options bet,dice,brawl,vip" to listOf(Asked(HasLuck(2), Tally(2)))

        // When
        val actual = Game(croupier, casino).pending(run).shown() to croupier.asked

        // Then
        assertEquals(expected, actual)
    }

    // The street has no choices, and the vault's one choice needs three marks. Neither has ended the story yet.
    @Test
    fun `a run in a scene that offers nothing waits on nothing`() {
        // Given
        val game = Game(Croupier(), casino)
        val expected = mapOf("street" to null, "vault" to null)

        // When
        val actual = expected.keys.associateWith { game.pending(aRunInTheCasino(story = inTheCasino(it))) }

        // Then
        assertEquals(expected, actual)
    }
}
