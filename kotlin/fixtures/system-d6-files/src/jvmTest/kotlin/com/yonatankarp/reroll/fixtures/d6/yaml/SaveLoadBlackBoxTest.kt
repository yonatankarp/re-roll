package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where a recorded case stands after a step: the [session] played, the [screen] shown, and the step's refusal, if any. */
private class Stood(val session: Session, val screen: Screen, val refused: String?)

// A recorded case played again with its saves written to files and loaded from them at a table the packs open anew:
// each command answers, saves or loads, and the screens and refusals are those recorded. A save or a load that is
// refused tells nothing, so the screen after it shows the run as it stood with nothing told.
private fun Recorded.playedWithSaves(): Pair<List<Screen>, List<String?>> {
    val store = FileSaveStore(Files.createTempDirectory("saves"))
    val save = SaveRunService(store)
    val load = LoadRunService(d6Adventures(repository, PACKS), store)
    val start = shippedTable(adventure).start(Seed(seed), emptyMap())
    val stood = steps.drop(1).runningFold(Stood(start, start.screen, null)) { before, (command, _) ->
        val quiet = before.screen.copy(told = emptyList())
        val named = if (command is Map<*, *>) command else emptyMap<Any?, Any?>()
        val saving = named["save"]
        val loading = named["load"]
        when {
            saving is String -> Stood(before.session.also { save(it, saving) }, quiet, null)
            loading is String -> when (val restored = load(SaveName(PluginId.of(adventure), loading))) {
                is Restored.Playing -> Stood(restored.session, restored.session.screen, null)
                Restored.NoSuchSave -> Stood(before.session, quiet, "noSuchSave")
                is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> error("Not taken up: $restored")
            }
            else -> when (val answered = before.session.answer(Option.Id(before.screen.optionFor(command)))) {
                is Answered.Next -> Stood(answered.session, answered.session.screen, null)
                is Answered.Refused -> error("The answer $command was refused: ${answered.reason.said}")
            }
        }
    }
    return stood.map { it.screen } to stood.map { it.refused }
}

// The black-box cases of the d6 packs that save a run and load it again.
class SaveLoadBlackBoxTest {
    @Test
    fun `a goblin ambush saved while d6 waits on its cost shows the recorded screens and refusals once loaded`() {
        // Given
        val case = Recorded.of("goblin-ambush", "save-load")
        val expected = case.screens to case.refusals

        // When
        val actual = case.playedWithSaves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a haunted house saved in the hallway shows the recorded screens once loaded and played on another way`() {
        // Given
        val case = Recorded.of("haunted-house", "save-load")
        val expected = case.screens to case.refusals

        // When
        val actual = case.playedWithSaves()

        // Then
        assertEquals(expected, actual)
    }
}
