package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.story.state.EndReason
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

// The game's own content source over what the installers carry, played through the use cases the window calls: the
// shipped D&D adventures read from the bundle, each run played, saved and shown under D&D. The runs are the recorded
// smart bot's from seed bot-0, and each step shows the decision and the lines the recorded game showed there.
class ShippedAdventuresTest {
    private val adventures = shippedAdventures(bundled)

    @Test
    fun `the shelf holds the two shipped adventures and nothing else`() {
        // Given
        val expected = listOf("Ambush on the Old Road", "The House on Mere Lane")

        // When
        val actual = ListAdventuresService(adventures)().map { it.title }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin ambush plays from the shelf to the heros first turn in its first fight`() {
        // Given
        val expected = listOf(
            "dnd5.5e:chooseCharacter" to emptyList(),
            "scene:road" to listOf("You are playing Corin Vale, a Human Wizard.", "Two dead horses block the trail, and the crows have not touched them."),
            "dnd5.5e:reaction:player:initiative" to listOf("Perception check: rolled 3, total 6 against DC 12, failure.", "A fight breaks out!"),
            "dnd5.5e:turn:player:1:ab0" to emptyList(),
        )

        // When
        val actual = played(GOBLIN_AMBUSH, STORY, WIZARD, "0", "decline").map { it.pending?.id to it.lines.map { line -> line.text } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the house on mere lane plays from the shelf to its ending`() {
        // Given
        val expected = listOf(
            "dnd5.5e:chooseCharacter" to emptyList(),
            "scene:hallway" to listOf("You are playing Corin Vale, a Human Wizard.", "The hallway smells of cold ash and old roses."),
            "scene:footsteps-above" to listOf(
                "The door is warm to the touch, and something pounds back hard enough to rattle the hinges.",
                "Slow footsteps cross the floor above, though the house has no upstairs.",
            ),
            "scene:cellar-door" to listOf("The door is warm to the touch, and something pounds back hard enough to rattle the hinges."),
            null to listOf("Athletics check: rolled 20, total 19 against DC 13, success.", "Cold air and starlight hit you as you stumble out onto Mere Lane."),
        ) to EndReason.Ending

        // When
        val runs = played(HAUNTED_HOUSE, NORMAL, WIZARD, "0", "0", "0")
        val actual = runs.map { it.pending?.id to it.lines.map { line -> line.text } } to runs.last().ended

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin ambush saved in its fight is taken up again where it stood`() {
        // Given
        val store = FileSaveStore(Files.createTempDirectory("saves"))
        val fighting = played(GOBLIN_AMBUSH, STORY, WIZARD, "0", "decline").last()
        SaveRunService(store)(fighting, NAME)
        val expected = fighting.pending?.id to fighting.inputs

        // When
        val actual = when (val restored = LoadRunService(adventures, store)(SaveName(GOBLIN_AMBUSH, NAME))) {
            is Restored.Playing -> restored.session.pending?.id to restored.session.inputs
            Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> null
        }

        // Then
        assertEquals(expected, actual)
    }

    /** The run of [adventure] at [difficulty] from seed bot-0, each of [answers] given in turn: the session at each step, the start's first. */
    private fun played(adventure: PluginId, difficulty: String, vararg answers: String): List<Session> {
        val started = StartRunService(adventures, OneSeed(SEED), autosave = null)(adventure, mapOf(DIFFICULTY to Option.Id(difficulty)))
        val start = when (started) {
            is Started.Playing -> started.session
            is Started.Refused -> error("The adventure is refused: ${started.issues}")
        }
        return answers.runningFold(start) { session, answer ->
            when (val answered = AnswerDecisionService(autosave = null)(session, Option.Id(answer))) {
                is Answered.Next -> answered.session
                is Answered.Refused -> error("The answer $answer is refused: ${answered.reason.said}")
            }
        }
    }

    private companion object {
        val GOBLIN_AMBUSH = PluginId.of("goblin-ambush")
        val HAUNTED_HOUSE = PluginId.of("haunted-house")
        val DIFFICULTY = SystemSetting.Id("difficulty")
        const val SEED = "bot-0"
        const val STORY = "story"
        const val NORMAL = "normal"
        const val WIZARD = "srd52:pregen/wizard"
        const val NAME = "in the fight"
    }
}
