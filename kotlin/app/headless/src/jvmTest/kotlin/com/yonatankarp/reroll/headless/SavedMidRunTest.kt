package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

// A run of the d6 packs, wired as the headless game wires them, saved to a file in the middle, loaded from it and played
// on, ends in the very session of the run that never stopped.
class SavedMidRunTest {
    private val content = theD6Packs()
    private val store = FileSaveStore(Files.createTempDirectory("saves"))

    private fun startedFrom(seed: String): Session = when (val started = StartRunService(content, OneSeed(seed))(PluginId.of("goblin-ambush"), emptyMap())) {
        is Started.Playing -> started.session
        is Started.Refused -> error("Refused: ${started.issues}")
    }

    private fun Session.answered(vararg options: String): Session = options.fold(this) { session, option ->
        when (val answered = AnswerDecisionService(session, Option.Id(option))) {
            is Answered.Next -> answered.session
            is Answered.Refused -> error("Refused: ${answered.reason.said}")
        }
    }

    @Test
    fun `a goblin ambush saved while d6 waits on its cost and loaded plays on to the session that never stopped`() {
        // Given
        val expected = startedFrom("bot-4").answered("0", "takeTime", "spendLuck", "0")

        // When
        SaveRunService(store)(startedFrom("bot-4").answered("0", "takeTime"), "cost")
        val loaded = when (val restored = LoadRunService(content, store)(SaveName(PluginId.of("goblin-ambush"), "cost"))) {
            is Restored.Playing -> restored.session
            Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> error("Not taken up: $restored")
        }
        val actual = loaded.answered("spendLuck", "0")

        // Then
        assertEquals(expected, actual)
    }
}
