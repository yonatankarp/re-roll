package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.run.fixtures.D6Run
import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.aRunOnTheFerry
import com.yonatankarp.reroll.run.fixtures.crossing
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.round
import com.yonatankarp.reroll.run.fixtures.theRatsCost
import kotlin.test.Test
import kotlin.test.assertEquals

private fun D6Run.after(vararg events: RunEvent<D6State, D6Frame, ChooseCost, GainLuck>): D6Run =
    events.fold(this) { run, event -> Game(WatchedSystem(), crossing).apply(run, Happened.OfRun(event)) }

class GameRunEventsTest {
    // Whatever stood before, a run that starts stands where it started: on its own dice, with only the ferry's entry
    // to wait on, a story not yet anywhere and no luck.
    @Test
    fun `a run that starts stands where it started`() {
        // Given
        val midway = aRunOnTheFerry()
        val expected = aRunOnTheFerry(
            dice = RngState.fromSeed("crossing:fresh"),
            stack = listOf(enterScene("ferry")),
            story = crossing.begin(),
            system = luck(),
        )

        // When
        val actual = midway.after(RunEvent.RunStarted(expected))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolled dice leave the play dice where the roll stopped and nothing else changed`() {
        // Given
        val onTheFerry = aRunOnTheFerry()
        val stopped = RngState.fromSeed("crossing:rolled")
        val expected = aRunOnTheFerry(dice = stopped)

        // When
        val actual = onTheFerry.after(RunEvent.DiceRolled(listOf(Dice.Roll(6, 2)), stopped))

        // Then
        assertEquals(expected, actual)
    }

    // A second round against the rat goes on the first, and the shore's entry on that: the shore's is on top, and
    // the two rounds both wait.
    @Test
    fun `frames pushed wait on top of what was waiting in the order they were pushed`() {
        // Given
        val onTheFerry = aRunOnTheFerry(stack = listOf(enterScene("ferry"), round("rats", "rat")))
        val expected = aRunOnTheFerry(
            stack = listOf(enterScene("ferry"), round("rats", "rat"), round("rats", "rat"), enterScene("shore")),
        )

        // When
        val actual = onTheFerry.after(
            RunEvent.FramePushed(round("rats", "rat")),
            RunEvent.FramePushed(enterScene("shore")),
        )

        // Then
        assertEquals(expected, actual)
    }

    // The ferry's entry and a round against the rat each wait twice, the round on top: only that one goes.
    @Test
    fun `a frame popped takes off only what was waiting on top`() {
        // Given
        val waitingOnFour = aRunOnTheFerry(
            stack = listOf(enterScene("ferry"), round("rats", "rat"), enterScene("ferry"), round("rats", "rat")),
        )
        val expected = aRunOnTheFerry(stack = listOf(enterScene("ferry"), round("rats", "rat"), enterScene("ferry")))

        // When
        val actual = waitingOnFour.after(RunEvent.FramePopped)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frame popped when nothing waits leaves nothing waiting`() {
        // Given
        val waitingOnNothing = aRunOnTheFerry(stack = emptyList())
        val expected = aRunOnTheFerry(stack = emptyList())

        // When
        val actual = waitingOnNothing.after(RunEvent.FramePopped)

        // Then
        assertEquals(expected, actual)
    }

    // The decision is built twice, so the two runs are equal only if a decision is equal to another that asks the
    // same of the same actor.
    @Test
    fun `a run waiting on a decision is the same as one waiting on the same question`() {
        // Given
        val onTheFerry = aRunOnTheFerry()
        val expected = aRunOnTheFerry(stack = listOf(enterScene("ferry"), round("rats", "rat", "rat"), theRatsCost()))

        // When
        val actual = onTheFerry.after(RunEvent.FramePushed(theRatsCost()))

        // Then
        assertEquals(expected, actual)
    }
}
