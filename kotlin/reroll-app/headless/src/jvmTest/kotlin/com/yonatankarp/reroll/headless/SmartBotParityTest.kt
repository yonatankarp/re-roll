package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.SuggestAnswerService
import com.yonatankarp.reroll.bot.RandomBot
import com.yonatankarp.reroll.bot.Report
import com.yonatankarp.reroll.bot.Tested
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

// The smart bot on the goblin ambush at Normal, from the seeds bot-0 on, against smart runs recorded on the same seeds:
// where a run draws the recorded character and turns back to the village, it answers as recorded, answer for answer;
// and over two hundred runs its party is defeated at most fifteen times in a hundred, the band Normal is held to here.
class SmartBotParityTest {
    private fun smartRunsOnNormal(runs: Int): Report {
        val bot = RandomBot(
            StartRunService(dndAdventures(repository, listOf(DND_PLUGINS)), NumberedSeeds("bot"), autosave = null), AnswerDecisionService(autosave = null),
            ReplayRunService, limit = 5000, mapOf(SystemSetting.Id("difficulty") to Option.Id("normal")), SuggestAnswerService,
        )
        return when (val tested = bot.test(PluginId.of("goblin-ambush"), runs)) {
            is Tested.Reported -> tested.report
            is Tested.Refused -> error("Refused: ${tested.issues}")
        }
    }

    private fun answers(vararg answers: Pair<String, String>) = answers.map { (decision, option) -> Input.Answer(decision, Option.Id(option)) }

    @Test
    fun `three runs that turn back to the village answer as recorded`() {
        // Given
        val expected = listOf(
            Seed("bot-27") to answers("dnd5.5e:chooseCharacter" to "ready:srd52:class/monk", "dnd5.5e:build:player:sheet" to "accept", "scene:road" to "1"),
            Seed("bot-78") to answers("dnd5.5e:chooseCharacter" to "srd52:pregen/wizard", "scene:road" to "1"),
            Seed("bot-127") to answers("dnd5.5e:chooseCharacter" to "srd52:pregen/fighter", "scene:road" to "1"),
        )
        val seeds = expected.map { it.first }

        // When
        val actual = smartRunsOnNormal(runs = 128).runs.filter { it.seed in seeds }.map { it.seed to it.inputs.drop(1) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two hundred smart runs at normal are defeated at most fifteen times in a hundred`() {
        // Given
        val band = 0.0..15.0
        val expected = true

        // When
        val report = smartRunsOnNormal(runs = 200)
        val actual = 100.0 * report.defeats / report.runs.size in band

        // Then
        assertEquals(expected, actual)
    }
}
