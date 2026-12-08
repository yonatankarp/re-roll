package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.Outcome.Ended.Replay
import com.yonatankarp.reroll.bot.fixtures.ReplaysRefused
import com.yonatankarp.reroll.bot.fixtures.aBotOn
import com.yonatankarp.reroll.bot.fixtures.aCrossroadsTo
import com.yonatankarp.reroll.bot.fixtures.aLineOfForks
import com.yonatankarp.reroll.bot.fixtures.aLoop
import com.yonatankarp.reroll.bot.fixtures.anEndAtOnce
import com.yonatankarp.reroll.bot.fixtures.inputs
import com.yonatankarp.reroll.bot.fixtures.reported
import com.yonatankarp.reroll.bot.fixtures.scene
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a run stops and what is made of it. With the seed `bot-0` the line of forks 3, 5, 2, 7 is answered 1a, 2b,
// 3b, 4a, four answers to its ending.
class StoppingTest {
    private val line = aLineOfForks(3, 5, 2, 7)
    private val forks = setOf("fork-1", "fork-2", "fork-3", "fork-4").map(::scene).toSet()

    // A bot that would report every run it plays again as refused, so a run it does not play again shows it.
    private val noReplay = ReplaysRefused(Step.Refused.NothingWaiting)

    @Test
    fun `a run that comes to its ending is played again and found the same`() {
        // Given
        val expected = BotRun(
            Seed("bot-0"),
            inputs("fork-1" to "1a", "fork-2" to "2b", "fork-3" to "3b", "fork-4" to "4a"),
            Outcome.Ended(EndReason.Ending, scene("end"), forks + scene("end"), Replay.Same),
        )

        // When
        val actual = aBotOn(line, limit = 4).reported().runs.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run still waiting when the bot has answered its limit is too long and not played again`() {
        // Given
        val expected = BotRun(
            Seed("bot-0"),
            inputs("fork-1" to "1a", "fork-2" to "2b", "fork-3" to "3b"),
            Outcome.TooLong(scene("fork-4"), forks),
        )

        // When
        val actual = aBotOn(line, limit = 3, replays = noReplay).reported().runs.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bot that answers nothing leaves a run too long at its start`() {
        // Given
        val expected = BotRun(Seed("bot-0"), inputs(), Outcome.TooLong(scene("fork-1"), setOf(scene("fork-1"))))

        // When
        val actual = aBotOn(line, limit = 0, replays = noReplay).reported().runs.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story that ends at its start ends whatever the limit`() {
        // Given
        val expected = BotRun(Seed("bot-0"), inputs(), Outcome.Ended(EndReason.Ending, scene("gate"), setOf(scene("gate")), Replay.Same))

        // When
        val actual = aBotOn(anEndAtOnce(), limit = 0).reported().runs.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story that never ends is too long once the limit is answered`() {
        // Given
        val loop = scene("loop")
        val expected = BotRun(Seed("bot-0"), inputs("loop" to "again", "loop" to "again"), Outcome.TooLong(loop, setOf(loop)))

        // When
        val actual = aBotOn(aLoop(), limit = 2, replays = noReplay).reported().runs.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a defeat ends a run and is played again`() {
        // Given
        val expected = Outcome.Ended(EndReason.Defeat, scene("beyond"), setOf(scene("crossroads"), scene("beyond")), Replay.Same)

        // When
        val actual = aBotOn(aCrossroadsTo(EndReason.Defeat)).reported().runs.single().outcome

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead end stops a run and is not played again`() {
        // Given
        val expected = Outcome.DeadEnd(scene("beyond"), setOf(scene("crossroads"), scene("beyond")))

        // When
        val actual = aBotOn(aCrossroadsTo(EndReason.DeadEnd), replays = noReplay).reported().runs.single().outcome

        // Then
        assertEquals(expected, actual)
    }
}
