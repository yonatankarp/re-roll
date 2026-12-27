// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.bot.BotRun
import com.yonatankarp.reroll.bot.RandomBot
import com.yonatankarp.reroll.bot.Tested
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.turn.Step
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

// A run of the d6 packs, wired as the headless game wires them, saved to a file in the middle, loaded from it and played
// on, ends in the very session of the run that never stopped.
class SavedMidRunTest {
    private val aPlayersCard = SaveCard(SaveCard.Kind.Manual, Instant.parse("2026-12-08T12:00:00Z"), null, null, null, false)
    private val content = theD6Packs()
    private val store = FileSaveStore(Files.createTempDirectory("saves"))

    private fun startedFrom(seed: String): Session = when (val started = StartRunService(content, OneSeed(seed), autosave = null)(PluginId.of("goblin-ambush"), emptyMap())) {
        is Started.Playing -> started.session
        is Started.Refused -> error("Refused: ${started.issues}")
    }

    private fun Session.answered(vararg options: String): Session = options.fold(this) { session, option ->
        when (val answered = AnswerDecisionService(autosave = null)(session, Option.Id(option))) {
            is Answered.Next -> answered.session
            is Answered.Refused -> error("Refused: ${answered.reason.said}")
        }
    }

    private fun loaded(name: String): Session = when (val restored = LoadRunService(content, store)(SaveName(PluginId.of("goblin-ambush"), name))) {
        is Restored.Playing -> restored.session
        Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> error("Not taken up: $restored")
    }

    @Test
    fun `a goblin ambush saved while d6 waits on its cost and loaded plays on to the session that never stopped`() {
        // Given
        val expected = startedFrom("bot-4").answered("0", "takeTime", "spendLuck", "0")

        // When
        SaveRunService(store)(startedFrom("bot-4").answered("0", "takeTime"), "cost")
        val actual = loaded("cost").answered("spendLuck", "0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin ambush saved at its ending and loaded is played again by the bot as the same run`() {
        // Given
        SaveRunService(store)(startedFrom("bot-4").answered("0", "takeTime", "spendLuck", "0"), "ended")
        val bot = RandomBot(HandsOver(loaded("ended")), AnswerDecisionService(autosave = null), ReplayRunService, limit = 0)
        val expected = emptyList<BotRun>()

        // When
        val actual = when (val tested = bot.test(PluginId.of("goblin-ambush"), runs = 1)) {
            is Tested.Reported -> tested.report.failures
            is Tested.Refused -> error("Refused: ${tested.issues}")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin ambush whose save offers a cost d6 has none of refuses that answer in d6s words`() {
        // Given
        val sound = startedFrom("bot-4").answered("0").saved().text
        store.write(SaveName(PluginId.of("goblin-ambush"), "damaged"), SavedText(sound.replace("\"id\":\"takeTime\"", "\"id\":\"takeTim\"")), aPlayersCard)
        val expected: Step.Refused = Step.Refused.Unplayable("Not a cost: takeTim")

        // When
        val actual = when (val answered = AnswerDecisionService(autosave = null)(loaded("damaged"), Option.Id("takeTim"))) {
            is Answered.Refused -> answered.reason
            is Answered.Next -> answered.session
        }

        // Then
        assertEquals(expected, actual)
    }
}
