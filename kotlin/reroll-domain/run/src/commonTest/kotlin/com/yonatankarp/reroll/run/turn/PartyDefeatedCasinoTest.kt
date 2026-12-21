package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.adventureEnded
import com.yonatankarp.reroll.run.fixtures.afterEncounter
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.checkResolved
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
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

private val DEFEATED = Occurrence.Told(NarrativeEvent.PartyDefeated)
private val MARKED = Occurrence.Own(Marked)

/** The events of the casino's first turn under [croupier], from the seed chips, once the player has chosen [choice]. */
private fun firstTurn(croupier: Croupier, choice: String) =
    Game(croupier, casino).let { it.answered(it.started("chips"), choice).events }

// The casino under a croupier that tells of the party's defeat wherever it is handed something: the run records the
// adventure's end in defeat last of all that piece of work, and stops with what was still to do stacked.
class PartyDefeatedCasinoTest {
    @Test
    fun `a party defeated by an effect ends the adventure once the rest of the effects are put off`() {
        // Given
        val croupier = Croupier(onEffect = Call(listOf(DEFEATED)))
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(DEFEATED),
            pushed(toDo(gainLuck(2), goto("bar"))),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = firstTurn(croupier, "bet")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated after another event ends the adventure all the same`() {
        // Given
        val croupier = Croupier(onEffect = Call(listOf(MARKED, DEFEATED)))
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(MARKED),
            system(DEFEATED),
            pushed(toDo(gainLuck(2), goto("bar"))),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = firstTurn(croupier, "bet")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated before another event ends the adventure all the same`() {
        // Given
        val croupier = Croupier(onEffect = Call(listOf(DEFEATED, MARKED)))
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(DEFEATED),
            system(MARKED),
            pushed(toDo(gainLuck(2), goto("bar"))),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = firstTurn(croupier, "bet")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party told defeated twice ends the adventure once`() {
        // Given
        val croupier = Croupier(onEffect = Call(listOf(DEFEATED, DEFEATED)))
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(DEFEATED),
            system(DEFEATED),
            pushed(toDo(gainLuck(2), goto("bar"))),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = firstTurn(croupier, "bet")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated with an opening for the game master ends the adventure after the director is put off`() {
        // Given
        val croupier = Croupier(onEffect = Call(listOf(Occurrence.Told(NarrativeEvent.GmOpportunity), DEFEATED)))
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            system(DEFEATED),
            pushed(DIRECTOR),
            pushed(toDo(gainLuck(2), goto("bar"))),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = firstTurn(croupier, "bet")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated where the rule system wants a deal next ends the adventure with the deal never run`() {
        // Given
        val deal = CroupierFrame.Deal(Call(listOf(MARKED)))
        val croupier = Croupier(onEffect = Call(listOf(DEFEATED), listOf(Next.Run(deal))))
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(DEFEATED),
            pushed(toDo(gainLuck(2), goto("bar"))),
            pushed(Stacked.System(deal)),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = firstTurn(croupier, "bet")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated in the rule systems own frame ends the adventure`() {
        // Given
        val deal = CroupierFrame.Deal(Call(listOf(DEFEATED)))
        val croupier = Croupier(onEffect = Call(next = listOf(Next.Run(deal))))
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            pushed(toDo(gainLuck(2), goto("bar"))),
            pushed(Stacked.System(deal)),
            popped,
            system(DEFEATED),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = firstTurn(croupier, "bet")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated on a roll for the house ends the adventure after the check is resolved`() {
        // Given
        val croupier = Croupier(onCheck = Call(listOf(DEFEATED)))
        val expected = listOf(
            pushed(resolveChoice("floor", "dice")),
            popped,
            rolled(RngState(-1617719112, -1277427874, -1602140214, -1750840187), 6 to 1, 6 to 3),
            system(DEFEATED),
            story(checkResolved("hit")),
            pushed(toDo(setFlag("won"), goto("bar"))),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = firstTurn(croupier, "dice")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated as a brawl starts ends the adventure with its end still awaited`() {
        // Given
        val croupier = Croupier(onStart = Call(listOf(DEFEATED)))
        val expected = listOf(
            pushed(resolveChoice("floor", "brawl")),
            popped,
            pushed(toDo(startEncounter("brawl"), setFlag("brawled"), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            system(DEFEATED),
            pushed(afterEncounter("brawl", setFlag("brawled"), goto("bar"))),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = firstTurn(croupier, "brawl")

        // Then
        assertEquals(expected, actual)
    }
}
