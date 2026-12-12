package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.bot.Outcome.Ended.Replay
import com.yonatankarp.reroll.bot.fixtures.AnswersRefused
import com.yonatankarp.reroll.bot.fixtures.AnswersThrowing
import com.yonatankarp.reroll.bot.fixtures.ReplaysElsewhere
import com.yonatankarp.reroll.bot.fixtures.ReplaysRefused
import com.yonatankarp.reroll.bot.fixtures.ReplaysThrowing
import com.yonatankarp.reroll.bot.fixtures.ReplaysTheSame
import com.yonatankarp.reroll.bot.fixtures.ReplaysUntold
import com.yonatankarp.reroll.bot.fixtures.Walk
import com.yonatankarp.reroll.bot.fixtures.aBotOn
import com.yonatankarp.reroll.bot.fixtures.aLineOfForks
import com.yonatankarp.reroll.bot.fixtures.inputs
import com.yonatankarp.reroll.bot.fixtures.reported
import com.yonatankarp.reroll.bot.fixtures.scene
import com.yonatankarp.reroll.bot.fixtures.walkedFrom
import com.yonatankarp.reroll.fixtures.play.Answering
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// How a run fails: played again otherwise, or refused, or an answer that cannot be played. With the seed `bot-0` the
// line of forks 3, 5 is answered 1a, 2b to its ending.
class FailingTest {
    private val line = aLineOfForks(3, 5)
    private val walked = setOf("fork-1", "fork-2", "end").map(::scene).toSet()

    private fun played(answers: AnswerDecision = Answering, replays: ReplayRun = ReplaysTheSame): BotRun =
        aBotOn(line, answers = answers, replays = replays).reported().runs.single()

    private fun endedWith(replay: Replay) = Outcome.Ended(EndReason.Ending, scene("end"), walked, replay)

    @Test
    fun `a run played again to anywhere else diverged`() {
        // Given
        val elsewhere = ReplaysElsewhere(line.walkedFrom("bot-0"))
        val expected = endedWith(Replay.Diverged)

        // When
        val actual = played(replays = elsewhere).outcome

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run played again by the same answers to the same ending through other scenes diverged`() {
        // Given
        val elsewhere = ReplaysElsewhere(Walk(line, Seed("bot-0"), inputs("fork-1" to "1a", "fork-2" to "2b"), "end", listOf("fork-2", "end")))
        val expected = endedWith(Replay.Diverged)

        // When
        val actual = played(replays = elsewhere).outcome

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run played again that tells nothing of its last scene is the same run`() {
        // Given
        val expected = endedWith(Replay.Same)

        // When
        val actual = played(replays = ReplaysUntold).outcome

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that cannot be played again is refused in the words that say why`() {
        // Given
        val refusing = ReplaysRefused(Step.Refused.NotOffered(Option.Id("1z")))
        val expected = endedWith(Replay.Refused("Unknown option \"1z\""))

        // When
        val actual = played(replays = refusing).outcome

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `anything else thrown while a run is played again is not the bots to report`() {
        // Given
        val broken = ReplaysThrowing(IllegalStateException("A fault in the rules"))
        val expected = "A fault in the rules"

        // When
        val actual = assertFailsWith<IllegalStateException> { played(replays = broken) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer refused breaks the run with what was put in before it`() {
        // Given
        val refusing = AnswersRefused(taken = 1, Step.Refused.NotOffered(Option.Id("2b")))
        val expected = BotRun(Seed("bot-0"), inputs("fork-1" to "1a"), Outcome.Broke("Unknown option \"2b\""))

        // When
        val actual = played(answers = refusing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer the rules cannot play breaks the run in the words that say why`() {
        // Given
        val refusing = AnswersRefused(taken = 0, Step.Refused.Unplayable("Not a cost: spendL[uck"))
        val expected = BotRun(Seed("bot-0"), inputs(), Outcome.Broke("Not a cost: spendL[uck"))

        // When
        val actual = played(answers = refusing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `anything else thrown by an answer is not the bots to report`() {
        // Given
        val broken = AnswersThrowing(taken = 0, IllegalStateException("A fault in the rules"))
        val expected = "A fault in the rules"

        // When
        val actual = assertFailsWith<IllegalStateException> { played(answers = broken) }.message

        // Then
        assertEquals(expected, actual)
    }
}
