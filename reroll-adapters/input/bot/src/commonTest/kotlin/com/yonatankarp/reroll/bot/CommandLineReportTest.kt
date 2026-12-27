package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.fixtures.AnswersRefused
import com.yonatankarp.reroll.bot.fixtures.BEFORE_ANY_SCENE
import com.yonatankarp.reroll.bot.fixtures.OpensNothing
import com.yonatankarp.reroll.bot.fixtures.Place
import com.yonatankarp.reroll.bot.fixtures.Ran
import com.yonatankarp.reroll.bot.fixtures.ReplaysDiverged
import com.yonatankarp.reroll.bot.fixtures.ReplaysRefused
import com.yonatankarp.reroll.bot.fixtures.Trail
import com.yonatankarp.reroll.bot.fixtures.aCrossroadsTo
import com.yonatankarp.reroll.bot.fixtures.aDeadEnd
import com.yonatankarp.reroll.bot.fixtures.aLoop
import com.yonatankarp.reroll.bot.fixtures.deadEndFailure
import com.yonatankarp.reroll.bot.fixtures.ranWith
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// What the command line tells of each adventure, in the old command line's words: the report on the output, and the
// first five failures, with the seed and inputs that play each again, on the error stream.
class CommandLineReportTest {
    @Test
    fun `an adventure whose runs all end well is told with no failure`() {
        // Given
        val expected = Ran(
            listOf(
                "crossroads: 3 runs", "  Final scenes: {\"beyond\":3}", "  Party defeats: 0", "  Defeats by scene: {}", "  Unvisited scenes: unseen",
                "  Failures: 0",
            ),
            emptyList(),
            0,
        )

        // When
        val actual = ranWith("3", trails = mapOf("crossroads" to aCrossroadsTo(EndReason.Ending)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the scenes no run entered are told one after another and the runs that ended before any scene as none`() {
        // Given
        val trail = Trail(
            listOf(BEFORE_ANY_SCENE to Place.End(EndReason.Ending), "east" to Place.End(EndReason.Ending), "west" to Place.End(EndReason.Ending)),
        )
        val expected = listOf(
            "wilds: 2 runs", "  Final scenes: {\"none\":2}", "  Party defeats: 0", "  Defeats by scene: {}", "  Unvisited scenes: east, west", "  Failures: 0",
        )

        // When
        val actual = ranWith("2", trails = mapOf("wilds" to trail)).out

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `runs that come to a dead end are told as failures five at most with the inputs that play each again`() {
        // Given
        val expected = Ran(
            listOf("dead-end: 7 runs", "  Final scenes: {\"stuck\":7}", "  Party defeats: 0", "  Defeats by scene: {}", "  Unvisited scenes: end", "  Failures: 7"),
            (0..4).map { deadEndFailure("bot-$it") },
            1,
        )

        // When
        val actual = ranWith("7", trails = mapOf("dead-end" to aDeadEnd()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defeats are counted and every scene entered is visited`() {
        // Given
        val expected = listOf("rout: 2 runs", "  Final scenes: {\"beyond\":2}", "  Party defeats: 2", "  Defeats by scene: {\"beyond\":2}", "  Unvisited scenes: unseen", "  Failures: 0")

        // When
        val actual = ranWith("2", trails = mapOf("rout" to aCrossroadsTo(EndReason.Defeat))).out

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run too long is told by the scene it stood in when the bot stopped`() {
        // Given
        val answers = List(5000) { ",{\"kind\":\"answer\",\"decisionId\":\"scene:loop\",\"optionId\":\"again\"}" }
        val expected = listOf("  bot-0: tooLong at scene loop\n    Inputs: [{\"kind\":\"start\"}${answers.joinToString("")}]")

        // When
        val actual = ranWith("1", trails = mapOf("loop" to aLoop())).err

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run played again elsewhere or refused is told so`() {
        // Given
        val trails = mapOf("crossroads" to aCrossroadsTo(EndReason.Ending))
        val inputs = "[{\"kind\":\"start\"},{\"kind\":\"answer\",\"decisionId\":\"scene:crossroads\",\"optionId\":\"go\"}]"
        val expected = listOf(
            listOf("  bot-0: Replay diverged\n    Inputs: $inputs"),
            listOf("  bot-0: No decision is waiting\n    Inputs: $inputs"),
        )

        // When
        val actual = listOf(
            ranWith("1", trails = trails, replays = ReplaysDiverged),
            ranWith("1", trails = trails, replays = ReplaysRefused(Step.Refused.NothingWaiting)),
        ).map { it.err }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer refused breaks the run and tells the inputs before it`() {
        // Given
        val expected = listOf("  bot-0: Unknown option \"go\"\n    Inputs: [{\"kind\":\"start\"}]")

        // When
        val actual = ranWith(
            "1", trails = mapOf("crossroads" to aCrossroadsTo(EndReason.Ending)),
            answers = AnswersRefused(0, Step.Refused.NotOffered(Option.Id("go"))),
        ).err

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be opened is told its issues on the error stream after its id`() {
        // Given
        val issues = listOf(Issue("tale", "tale/scenes.yaml", "unknown scene"), Issue("lore", null, "missing plugin \"lore-world\""))
        val expected = Ran(emptyList(), listOf("tale: [tale] tale/scenes.yaml: unknown scene", "tale: [lore] missing plugin \"lore-world\""), 1)

        // When
        val actual = ranWith("1", trails = mapOf("tale" to aDeadEnd()), opens = { OpensNothing(issues) })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defeats before any scene are told by scene as none`() {
        // Given
        val trail = Trail(listOf(BEFORE_ANY_SCENE to Place.End(EndReason.Defeat), "gate" to Place.End(EndReason.Ending)))
        val expected = listOf(
            "ambush: 3 runs", "  Final scenes: {\"none\":3}", "  Party defeats: 3", "  Defeats by scene: {\"none\":3}",
            "  Unvisited scenes: gate", "  Failures: 0",
        )

        // When
        val actual = ranWith("3", trails = mapOf("ambush" to trail)).out

        // Then
        assertEquals(expected, actual)
    }
}
