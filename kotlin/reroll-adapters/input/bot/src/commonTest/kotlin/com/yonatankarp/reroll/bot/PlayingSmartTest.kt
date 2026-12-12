package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.fixtures.DrawingAnswers
import com.yonatankarp.reroll.bot.fixtures.OpensTrail
import com.yonatankarp.reroll.bot.fixtures.ReplaysTheSame
import com.yonatankarp.reroll.bot.fixtures.Suggesting
import com.yonatankarp.reroll.bot.fixtures.aCrossroadsTo
import com.yonatankarp.reroll.bot.fixtures.aLineOfForks
import com.yonatankarp.reroll.bot.fixtures.inputs
import com.yonatankarp.reroll.bot.fixtures.ranWith
import com.yonatankarp.reroll.bot.fixtures.reported
import com.yonatankarp.reroll.fixtures.play.Answering
import com.yonatankarp.reroll.fixtures.seed.SeedsAfter
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// Playing sensibly: a decision the rule system's tactics suggest an answer to is answered with it, drawing nothing of
// the bot's own; the rest are drawn as ever. Only `--smart` asks the tactics.
class PlayingSmartTest {
    private val trail = aLineOfForks(3, 5, 2, 7)

    @Test
    fun `a suggested answer is taken and the next decisions draw as if it had drawn nothing`() {
        // Given
        val tactics = Suggesting(mapOf("scene:fork-1" to "1c"))
        val bot = RandomBot(OpensTrail(trail, SeedsAfter("bot")), Answering, ReplaysTheSame, limit = 300, tactics = tactics)
        val dice = SeededDice(RngState.fromSeed("bot-0:bot"))
        val expected = listOf(inputs("fork-1" to "1c", "fork-2" to "2${'a' + dice.below(5)}", "fork-3" to "3${'a' + dice.below(2)}", "fork-4" to "4${'a' + dice.below(7)}"))

        // When
        val actual = bot.reported(runs = 1).runs.map { it.inputs }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tactics draw on the bot's own dice, those of the run's seed for the bot`() {
        // Given
        val bot = RandomBot(OpensTrail(trail, SeedsAfter("bot")), Answering, ReplaysTheSame, limit = 300, tactics = DrawingAnswers)
        val dice = SeededDice(RngState.fromSeed("bot-0:bot"))
        val expected = listOf(
            inputs(
                "fork-1" to "1${'a' + dice.below(3)}",
                "fork-2" to "2${'a' + dice.below(5)}",
                "fork-3" to "3${'a' + dice.below(2)}",
                "fork-4" to "4${'a' + dice.below(7)}",
            ),
        )

        // When
        val actual = bot.reported(runs = 1).runs.map { it.inputs }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tactics are asked of every decision under smart`() {
        // Given
        val tactics = Suggesting(emptyMap())
        val expected = 2

        // When
        ranWith("2", "--smart", trails = mapOf("crossroads" to aCrossroadsTo(EndReason.Ending)), tactics = tactics)
        val actual = tactics.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tactics are never asked without smart`() {
        // Given
        val tactics = Suggesting(mapOf("scene:crossroads" to "go"))
        val expected = 0

        // When
        ranWith("2", trails = mapOf("crossroads" to aCrossroadsTo(EndReason.Ending)), tactics = tactics)
        val actual = tactics.asked

        // Then
        assertEquals(expected, actual)
    }
}
