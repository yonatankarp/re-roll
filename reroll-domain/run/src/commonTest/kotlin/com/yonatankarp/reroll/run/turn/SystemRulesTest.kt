package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Applied
import com.yonatankarp.reroll.run.fixtures.Asked
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.Resolved
import com.yonatankarp.reroll.run.fixtures.Started
import com.yonatankarp.reroll.run.fixtures.Tally
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.gainLuck
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// What the rule system is handed when the story asks it something: the run as it stands, and the play dice. The
// croupier marks each bet it is handed, rolls a d6 for each effect, check and encounter, and remembers all of it.
class SystemRulesTest {
    // The second bet is handed the mark the first one made.
    @Test
    fun `each system effect is handed the run as the effects before it left it`() {
        // Given
        val croupier = Croupier(onEffect = Call(listOf(Occurrence.Own(Marked))))
        val game = Game(croupier, casino)
        val expected = listOf(Applied(GainLuck(1), Tally(0), 2), Applied(GainLuck(2), Tally(1), 4))

        // When
        val actual = game.answered(game.started("chips"), "bet").let { croupier.applied }

        // Then
        assertEquals(expected, actual)
    }

    // Each bet is marked and wants a deal: each deal runs once its bet's mark is folded in.
    @Test
    fun `the rule systems own frame is run with the run as it stands`() {
        // Given
        val dealt = Next.Run(CroupierFrame.Deal(Call()))
        val croupier = Croupier(onEffect = Call(listOf(Occurrence.Own(Marked)), listOf(dealt)))
        val game = Game(croupier, casino)
        val expected = listOf(Tally(1), Tally(2))

        // When
        val actual = game.answered(game.started("chips"), "bet").let { croupier.dealt }

        // Then
        assertEquals(expected, actual)
    }

    // Each bet's d6 is the play dice's next roll, recorded once with where the dice stopped, and nothing else rolls.
    @Test
    fun `each system effect rolls once on the play dice and the roll is recorded`() {
        // Given
        val game = Game(Croupier(), casino)
        val floor = game.started("chips")
        val expected = listOf(
            pushed(resolveChoice("floor", "bet")),
            popped,
            pushed(toDo(gainLuck(1), gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(1799224640, -1612939641, 335282158, -1750840188), 6 to 1),
            pushed(toDo(gainLuck(2), goto("bar"))),
            popped,
            rolled(RngState(-1617719112, -1277427874, -1602140214, -1750840187), 6 to 3),
            pushed(toDo(goto("bar"))),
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

    // The floor still offers other choices, so the party may flee and a stand-off is a win; the adventure plans
    // nothing for a defeat. The brawl starts after the two marked bets, and on the play dice's third roll.
    @Test
    fun `an encounter starts with what the adventure planned for its end and the run as it stands`() {
        // Given
        val croupier = Croupier(onEffect = Call(listOf(Occurrence.Own(Marked))))
        val game = Game(croupier, casino)
        val floor = game.answering(game.started("chips"), "bet", "0").last()
        val expected = listOf(Started(Encounter.Id("brawl"), Encounter.Options(true, true, false), Tally(2), 6))

        // When
        val actual = game.answered(floor, "brawl").let { croupier.started }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check is resolved with the run as it stands and the play dice`() {
        // Given
        val croupier = Croupier(onEffect = Call(listOf(Occurrence.Own(Marked))))
        val game = Game(croupier, casino)
        val floor = game.answering(game.started("chips"), "bet", "0").last()
        val expected = listOf(Resolved(D6Check(Risk.Low), Tally(2), 12))

        // When
        val actual = game.answered(floor, "dice").let { croupier.resolved }

        // Then
        assertEquals(expected, actual)
    }

    // The back room needs two marks, which the two bets made: back on the floor, it is open.
    @Test
    fun `a condition is answered by the run as it stands`() {
        // Given
        val game = Game(Croupier(onEffect = Call(listOf(Occurrence.Own(Marked)))), casino)
        val floor = game.started("chips")
        val expected = "scene scene:floor options bet,dice,brawl,vip"

        // When
        val actual = game.answering(floor, "bet", "0").last().pending.shown()

        // Then
        assertEquals(expected, actual)
    }

    // The floor asks for two marks as the run opens, again when the bet is checked against what it offers, and once
    // more back from the bar, with the marks as they then stand. The bar asks for none.
    @Test
    fun `the scene asks the rule system each condition once each time it is asked what it offers`() {
        // Given
        val croupier = Croupier(onEffect = Call(listOf(Occurrence.Own(Marked))))
        val game = Game(croupier, casino)
        val floor = game.started("chips")
        val expected = listOf(Asked(HasLuck(2), Tally(0)), Asked(HasLuck(2), Tally(0)), Asked(HasLuck(2), Tally(2)))

        // When
        val actual = game.answering(floor, "bet", "0").let { croupier.asked }

        // Then
        assertEquals(expected, actual)
    }
}
