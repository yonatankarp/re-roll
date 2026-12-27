package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.afterEncounter
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.beatFired
import com.yonatankarp.reroll.run.fixtures.cashIn
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.checkResolved
import com.yonatankarp.reroll.run.fixtures.ended
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.flagSet
import com.yonatankarp.reroll.run.fixtures.gainLuck
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.setFlag
import com.yonatankarp.reroll.run.fixtures.startEncounter
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

private val MARKED = Occurrence.Own(Marked)
private val OPENING = Occurrence.Told(NarrativeEvent.GmOpportunity)
private val A_COUNT = Next.Run(CroupierFrame.Countdown(0))
private val CASH_IN = Next.Ask(cashIn(Call()))
private val STARTED_BRAWL = Occurrence.Told(NarrativeEvent.EncounterStarted(Encounter.Id("brawl")))

// In what order a piece of work records what the rule system made of it and what the story made of it: what the
// system says happened before the story's own events, and what it wants next on top of what the story waits on.
class SettleOrderTest {
    // The croupier marks the roll and wants a count from one, then another count: the mark comes before the check's
    // outcome, and both counts run, in the order wanted, before the result named for the outcome.
    @Test
    fun `what the rule system made of a check comes before what the story made of it`() {
        // Given
        val counts = listOf(Next.Run(CroupierFrame.Countdown(1)), A_COUNT)
        val game = Game(Croupier(onCheck = Call(listOf(MARKED), counts)), casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "dice")),
            popped,
            rolled(RngState(-1617719112, -1277427874, -1602140214, -1750840187), 6 to 1, 6 to 3),
            system(Occurrence.Own(Marked)),
            story(checkResolved("hit")),
            pushed(toDo(setFlag("won"), goto("bar"))),
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            pushed(Stacked.System(CroupierFrame.Countdown(1))),
            popped,
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            popped,
            popped,
            popped,
            story(flagSet("won")),
            pushed(toDo(goto("bar"))),
            popped,
            pushed(enterScene("bar")),
            popped,
            story(entered("bar")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.answered(floor, "dice").events

        // Then
        assertEquals(expected, actual)
    }

    // Each bet wants two counts alike: both run, each on its own, before the next bet.
    @Test
    fun `what the rule system wants after an effect runs before the effects still to come`() {
        // Given
        val game = Game(Croupier(onEffect = Call(next = listOf(A_COUNT, A_COUNT))), casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            pushed(toDo(gainLuck(2), goto("bar"))),
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            popped,
            popped,
            popped,
            rolled(RngState(-1617719112, -1277427874, -1602140214, -1750840187), 6 to 3),
            pushed(toDo(goto("bar"))),
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            popped,
            popped,
            popped,
            pushed(enterScene("bar")),
            popped,
            story(entered("bar")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.answered(floor, "bet").events

        // Then
        assertEquals(expected, actual)
    }

    // The brawl's deal runs over the story's wait for its end, which then lets the choice's flag and goto happen.
    @Test
    fun `what the rule system wants at the start of an encounter runs before the story waits for its end`() {
        // Given
        val deal =
            Next.Run(CroupierFrame.Deal(Call(listOf(Occurrence.Told(ended("brawl", Encounter.Outcome.Victory))))))
        val game = Game(Croupier(onStart = Call(listOf(STARTED_BRAWL), listOf(deal))), casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "brawl")),
            popped,
            pushed(toDo(startEncounter("brawl"), setFlag("brawled"), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(Occurrence.Told(NarrativeEvent.EncounterStarted(Encounter.Id("brawl")))),
            pushed(afterEncounter("brawl", setFlag("brawled"), goto("bar"))),
            pushed(
                Stacked.System(
                    CroupierFrame.Deal(
                        Call(listOf(Occurrence.Told(ended("brawl", Encounter.Outcome.Victory))), listOf()),
                    ),
                ),
            ),
            popped,
            system(Occurrence.Told(ended("brawl", Encounter.Outcome.Victory))),
            popped,
            pushed(toDo(setFlag("brawled"), goto("bar"))),
            popped,
            story(flagSet("brawled")),
            pushed(toDo(goto("bar"))),
            popped,
            pushed(enterScene("bar")),
            popped,
            story(entered("bar")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.answered(floor, "brawl").events

        // Then
        assertEquals(expected, actual)
    }

    // The croupier tells of an opening and then marks the lost roll. The director waits under everything the check led
    // to: the count, the lost flag, the bar and its own turn there. Only then does it have its turn for the opening,
    // and the pit boss's beat fires.
    @Test
    fun `an opening for the game master gives the director a turn once all that follows is done`() {
        // Given
        val croupier =
            Croupier(onCheck = Call(listOf(OPENING, MARKED), listOf(A_COUNT)), checksComeOut = Outcomes.Key("miss"))
        val game = Game(croupier, casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "dice")),
            popped,
            rolled(RngState(-1617719112, -1277427874, -1602140214, -1750840187), 6 to 1, 6 to 3),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            system(Occurrence.Own(Marked)),
            story(checkResolved("miss")),
            pushed(DIRECTOR),
            pushed(toDo(setFlag("lost"), goto("bar"))),
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            popped,
            popped,
            story(flagSet("lost")),
            pushed(toDo(goto("bar"))),
            popped,
            pushed(enterScene("bar")),
            popped,
            story(entered("bar")),
            pushed(DIRECTOR),
            popped,
            rolled(RngState(-1283321183, -1534360038, -462951229, -1750840186), 1 to 0),
            story(beatFired("pit-boss")),
            pushed(enterScene("office")),
            popped,
            story(entered("office")),
            pushed(DIRECTOR),
            popped,
            popped,
        )

        // When
        val actual = game.answered(floor, "dice").events

        // Then
        assertEquals(expected, actual)
    }

    // The croupier marks the lost roll and only then tells of an opening: the director has its turn all the same, in
    // the same place.
    @Test
    fun `an opening for the game master told after another event still gives the director a turn`() {
        // Given
        val croupier =
            Croupier(onCheck = Call(listOf(MARKED, OPENING), listOf(A_COUNT)), checksComeOut = Outcomes.Key("miss"))
        val game = Game(croupier, casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "dice")),
            popped,
            rolled(RngState(-1617719112, -1277427874, -1602140214, -1750840187), 6 to 1, 6 to 3),
            system(Occurrence.Own(Marked)),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            story(checkResolved("miss")),
            pushed(DIRECTOR),
            pushed(toDo(setFlag("lost"), goto("bar"))),
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            popped,
            popped,
            story(flagSet("lost")),
            pushed(toDo(goto("bar"))),
            popped,
            pushed(enterScene("bar")),
            popped,
            story(entered("bar")),
            pushed(DIRECTOR),
            popped,
            rolled(RngState(-1283321183, -1534360038, -462951229, -1750840186), 1 to 0),
            story(beatFired("pit-boss")),
            pushed(enterScene("office")),
            popped,
            story(entered("office")),
            pushed(DIRECTOR),
            popped,
            popped,
        )

        // When
        val actual = game.answered(floor, "dice").events

        // Then
        assertEquals(expected, actual)
    }

    // The lost brawl was planned nothing for: its wait does nothing once the fight is over, and the party stays put.
    @Test
    fun `an encounter lost that the adventure planned nothing for does nothing once it ends`() {
        // Given
        val deal = Next.Run(CroupierFrame.Deal(Call(listOf(Occurrence.Told(ended("brawl", Encounter.Outcome.Defeat))))))
        val game = Game(Croupier(onStart = Call(listOf(STARTED_BRAWL), listOf(deal))), casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "brawl")),
            popped,
            pushed(toDo(startEncounter("brawl"), setFlag("brawled"), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(Occurrence.Told(NarrativeEvent.EncounterStarted(Encounter.Id("brawl")))),
            pushed(afterEncounter("brawl", setFlag("brawled"), goto("bar"))),
            pushed(
                Stacked.System(
                    CroupierFrame.Deal(
                        Call(listOf(Occurrence.Told(ended("brawl", Encounter.Outcome.Defeat))), listOf()),
                    ),
                ),
            ),
            popped,
            system(Occurrence.Told(ended("brawl", Encounter.Outcome.Defeat))),
            popped,
        )

        // When
        val actual = game.answered(floor, "brawl").events

        // Then
        assertEquals(expected, actual)
    }

    // The fled brawl was planned nothing for either: its wait takes the party back into the floor, where it began.
    @Test
    fun `an encounter fled that the adventure planned nothing for goes back into the scene it began in`() {
        // Given
        val deal = Next.Run(CroupierFrame.Deal(Call(listOf(Occurrence.Told(ended("brawl", Encounter.Outcome.Flee))))))
        val game = Game(Croupier(onStart = Call(listOf(STARTED_BRAWL), listOf(deal))), casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "brawl")),
            popped,
            pushed(toDo(startEncounter("brawl"), setFlag("brawled"), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(Occurrence.Told(NarrativeEvent.EncounterStarted(Encounter.Id("brawl")))),
            pushed(afterEncounter("brawl", setFlag("brawled"), goto("bar"))),
            pushed(
                Stacked.System(
                    CroupierFrame.Deal(
                        Call(listOf(Occurrence.Told(ended("brawl", Encounter.Outcome.Flee))), listOf()),
                    ),
                ),
            ),
            popped,
            system(Occurrence.Told(ended("brawl", Encounter.Outcome.Flee))),
            popped,
            pushed(toDo(goto("floor"))),
            popped,
            pushed(enterScene("floor")),
            popped,
            story(entered("floor")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.answered(floor, "brawl").events

        // Then
        assertEquals(expected, actual)
    }

    // Asked first, the cash-in decision is pushed last, on top of the count, and the run stops on it at once.
    @Test
    fun `a decision the rule system asks first stops the run before anything it wants after it`() {
        // Given
        val game = Game(Croupier(onEffect = Call(next = listOf(CASH_IN, A_COUNT))), casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            pushed(toDo(gainLuck(2), goto("bar"))),
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            pushed(Stacked.Waiting(cashIn(Call(listOf(), listOf())))),
        )

        // When
        val actual = game.answered(floor, "bet").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision the rule system asks after a frame stops the run once that frame has run`() {
        // Given
        val game = Game(Croupier(onEffect = Call(next = listOf(A_COUNT, CASH_IN))), casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            pushed(toDo(gainLuck(2), goto("bar"))),
            pushed(Stacked.Waiting(cashIn(Call(listOf(), listOf())))),
            pushed(Stacked.System(CroupierFrame.Countdown(0))),
            popped,
        )

        // When
        val actual = game.answered(floor, "bet").events

        // Then
        assertEquals(expected, actual)
    }
}
