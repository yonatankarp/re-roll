package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.bot.Outcome
import com.yonatankarp.reroll.bot.RandomBot
import com.yonatankarp.reroll.bot.Tested
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The bot's goblin ambush from the seed bot-3 checks the treeline, rolling one die, and drives the goblins off to the
// safe road. Played again, it must come out the same to the last die.
class ReplayedOtherwiseTest {
    private fun scene(name: String) = Scene.Id(requireNotNull(Slug.parse(name)))

    @Test
    fun `a goblin ambush played again whose one die falls one face otherwise has diverged`() {
        // Given
        val bot = RandomBot(StartRunService(theD6Packs(), OneSeed("bot-3"), autosave = null), AnswerDecisionService(autosave = null), RollsOneFaceOtherwise, limit = 300)
        val expected = listOf(
            Outcome.Ended(EndReason.Ending, scene("safe-road"), setOf("road", "fight", "safe-road").map(::scene).toSet(), Outcome.Ended.Replay.Diverged),
        )

        // When
        val actual = when (val tested = bot.test(PluginId.of("goblin-ambush"), runs = 1)) {
            is Tested.Reported -> tested.report.failures.map { it.outcome }
            is Tested.Refused -> error("Refused: ${tested.issues}")
        }

        // Then
        assertEquals(expected, actual)
    }
}
