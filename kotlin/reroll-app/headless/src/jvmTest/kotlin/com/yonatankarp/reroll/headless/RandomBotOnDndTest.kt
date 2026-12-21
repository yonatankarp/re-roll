package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.bot.Outcome
import com.yonatankarp.reroll.bot.RandomBot
import com.yonatankarp.reroll.bot.Tested
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush as it ships, played under D&D by the random bot from the bot's own seeds: every run plays to an
// end the story knows, and played again from its seed and inputs comes out the same, its save alike to the last die.
class RandomBotOnDndTest {
    private val goblinAmbush = PluginId.of("goblin-ambush")

    private fun failures(runs: Int): List<Pair<String, Outcome>> {
        val bot = RandomBot(StartRunService(dndAdventures(repository, listOf(DND_PLUGINS)), NumberedSeeds("bot"), autosave = null), AnswerDecisionService(autosave = null), ReplayRunService, limit = 5000)
        return when (val tested = bot.test(goblinAmbush, runs)) {
            is Tested.Reported -> tested.report.failures.map { it.seed.toString() to it.outcome }
            is Tested.Refused -> error("Refused: ${tested.issues}")
        }
    }

    @Test
    fun `forty random runs of the goblin ambush under dnd each end and replay the same`() {
        // Given
        val expected = emptyList<Pair<String, Outcome>>()

        // When
        val actual = failures(runs = 40)

        // Then
        assertEquals(expected, actual)
    }
}
