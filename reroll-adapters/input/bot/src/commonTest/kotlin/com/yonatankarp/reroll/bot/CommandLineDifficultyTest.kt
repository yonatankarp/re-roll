package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.fixtures.OpensTrail
import com.yonatankarp.reroll.bot.fixtures.aCrossroadsTo
import com.yonatankarp.reroll.bot.fixtures.aDeadEnd
import com.yonatankarp.reroll.bot.fixtures.ranWith
import com.yonatankarp.reroll.fixtures.seed.SeedsAfter
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// `--difficulty=<option>`: every run of the command line starts with that option chosen for the difficulty, and a run
// that failed is told with the start that chose it.
class CommandLineDifficultyTest {
    private val crossroads = PluginId.of("crossroads")
    private val difficulty = SystemSetting.Id("difficulty")

    @Test
    fun `every run starts at the difficulty named`() {
        // Given
        val opens = OpensTrail(aCrossroadsTo(EndReason.Ending), SeedsAfter("bot"))
        val expected = List(2) { crossroads to mapOf(difficulty to Option.Id("hard")) }

        // When
        ranWith("2", "--difficulty=hard", trails = mapOf("crossroads" to aCrossroadsTo(EndReason.Ending)), opens = { opens })
        val actual = opens.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blank difficulty chooses none`() {
        // Given
        val opens = OpensTrail(aCrossroadsTo(EndReason.Ending), SeedsAfter("bot"))
        val expected = listOf(crossroads to emptyMap<SystemSetting.Id, Option.Id>())

        // When
        ranWith("1", "--difficulty=", trails = mapOf("crossroads" to aCrossroadsTo(EndReason.Ending)), opens = { opens })
        val actual = opens.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed run is told with the difficulty its start chose`() {
        // Given
        val expected = listOf(
            "  bot-0: deadEnd at scene stuck\n    Inputs: [{\"kind\":\"start\",\"settings\":{\"difficulty\":\"story\"}}," +
                "{\"kind\":\"answer\",\"decisionId\":\"scene:start\",\"optionId\":\"0\"}]",
        )

        // When
        val actual = ranWith("1", "--difficulty=story", trails = mapOf("pit" to aDeadEnd())).err

        // Then
        assertEquals(expected, actual)
    }
}
