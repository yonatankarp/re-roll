// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.AutosaveService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.RestartRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.nio.file.Files
import kotlin.io.path.deleteExisting
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertEquals

// Runs of the goblin ambush, each from the next numbered seed (bot-0, bot-1 and on), answered with the first choice
// offered and autosaved after each answer to files as the desktop keeps them, a minute apart.
class AutosavedRunsTest {
    private val ambush = PluginId.of("goblin-ambush")
    private val content = theD6Packs()
    private val root = Files.createTempDirectory("saves")
    private val store = FileSaveStore(root)
    private val starts = StartRunService(content, NumberedSeeds("bot"), autosave = null)
    private val autosave = AutosaveService(store, TickingClock())

    private fun started(): Session = when (val started = starts(ambush, emptyMap())) {
        is Started.Playing -> started.session
        is Started.Refused -> error("Refused: ${started.issues}")
    }

    /** The run on after [times] answers, each the first choice offered, each autosaved. */
    private fun Session.answered(times: Int = 1): Session = (1..times).fold(this) { session, _ ->
        when (val answered = AnswerDecisionService(autosave = null)(session, session.choices.first().choices.first().option)) {
            is Answered.Next -> answered.session.also(autosave::invoke)
            is Answered.Refused -> error("Refused: ${answered.reason.said}")
        }
    }

    private fun loaded(name: String): Session = when (val restored = LoadRunService(content, store)(SaveName(ambush, name))) {
        is Restored.Playing -> restored.session
        Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> error("Not taken up: $restored")
    }

    private fun kept(): List<String> = root.resolve("goblin-ambush").listDirectoryEntries("*.json").map { it.name }.sorted()

    @Test
    fun `a run is autosaved in its adventures folder under its seed and autosave with its card beside it`() {
        // Given
        val expected = listOf("bot-0-autosave.card", "bot-0-autosave.json")

        // When
        started().answered()
        val actual = root.resolve("goblin-ambush").listDirectoryEntries().map { it.name }.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run started again and answered once leaves the autosave of the run before as it was`() {
        // Given
        val before = started().answered(2)
        val expected = before.saved()

        // When
        when (val again = RestartRunService(starts)(before)) {
            is Started.Playing -> again.session.answered()
            is Started.Refused -> error("Refused: ${again.issues}")
        }
        val actual = loaded("bot-0-autosave").saved()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an earlier run taken up and answered once leaves the autosave of the run played since as it was`() {
        // Given
        started().answered()
        val since = started().answered(2)
        val expected = since.saved()

        // When
        loaded("bot-0-autosave").answered()
        val actual = loaded("bot-1-autosave").saved()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save made where the autosave stands taken up again leaves the autosave where it is`() {
        // Given
        SaveRunService(store)(started().answered(), "camp")
        val expected = listOf("bot-0-autosave.json", "camp.json")

        // When
        loaded("camp")
        val actual = kept()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an earlier save taken up and answered keeps the autosave further on as the runs earlier one`() {
        // Given
        val earlier = started().answered()
        SaveRunService(store)(earlier, "camp")
        val expected = earlier.answered().saved()

        // When
        loaded("camp").answered()
        val actual = loaded("bot-0-earlier-autosave").saved()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sixth run autosaved throws away the oldest autosave of the five before`() {
        // Given
        repeat(5) { started().answered() }
        val expected = listOf("bot-1-autosave.json", "bot-2-autosave.json", "bot-3-autosave.json", "bot-4-autosave.json", "bot-5-autosave.json")

        // When
        started().answered()
        val actual = kept()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave with no card is thrown away before the older ones with a card`() {
        // Given
        repeat(5) { started().answered() }
        root.resolve("goblin-ambush/bot-4-autosave.card").deleteExisting()
        val expected = listOf("bot-0-autosave.json", "bot-1-autosave.json", "bot-2-autosave.json", "bot-3-autosave.json", "bot-5-autosave.json")

        // When
        started().answered()
        val actual = kept()

        // Then
        assertEquals(expected, actual)
    }
}
