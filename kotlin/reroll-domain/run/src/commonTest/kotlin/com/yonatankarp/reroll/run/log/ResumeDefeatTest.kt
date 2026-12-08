package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.Skirmish
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.afterEncounter
import com.yonatankarp.reroll.run.fixtures.anArenaFight
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.gainLuck
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.taken
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.run.turn.pending
import com.yonatankarp.reroll.run.turn.step
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// Runs whose party was defeated, saved after the defeat and taken up again: the adventure stays ended in defeat,
// with what was still to do left stacked.
class ResumeDefeatTest {
    // The arena from s under a skirmish that routs the party as the fight starts, saved once the fight is chosen.
    private val routed = anArenaFight(Skirmish(routs = true))
    private val theRout = aSaveOf(routed.logOf("s", "0"), system = PluginId.of("turns"), seed = Seed("s"))

    @Test
    fun `a run saved after its partys defeat is taken up ended in defeat with the rest of the choice stacked`() {
        // Given
        val expected = EndReason.Defeat to listOf(afterEncounter("fight", goto("end")))

        // When
        val actual = routed.resume(theRout).taken?.let { it.story.ended to it.stack }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up after its partys defeat waits on nothing`() {
        // Given
        val expected = null

        // When
        val actual = routed.pending(checkNotNull(routed.resume(theRout).taken))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer to a run taken up after its partys defeat is refused as nothing waits`() {
        // Given
        val answer = Input.Answer("scene:start", Option.Id("0"))
        val expected = Step.Refused.NothingWaiting

        // When
        val actual = routed.step(checkNotNull(routed.resume(theRout).taken), answer)

        // Then
        assertEquals(expected, actual)
    }

    // The casino from chips under a croupier that tells of the party's defeat at the first effect of the first bet.
    @Test
    fun `a run taken up after its party was defeated by an effect keeps the rest of the effects stacked`() {
        // Given
        val game = Game(Croupier(onEffect = Call(listOf(Occurrence.Told(NarrativeEvent.PartyDefeated)))), casino)
        val save = aSaveOf(game.logOf("chips", "bet"), system = PluginId.of("croupier"), seed = Seed("chips"))
        val expected = Triple(
            EndReason.Defeat,
            listOf(toDo(gainLuck(2), goto("bar"))),
            RngState(1799224640, -1612939641, 335282158, -1750840188),
        )

        // When
        val actual = game.resume(save).taken?.let { Triple(it.story.ended, it.stack, it.dice) }

        // Then
        assertEquals(expected, actual)
    }
}
