package com.yonatankarp.reroll.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.AutosaveService
import com.yonatankarp.reroll.application.usecase.DeleteSaveService
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.application.usecase.ListSavesService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.ReadPictureService
import com.yonatankarp.reroll.application.usecase.ReadSoundService
import com.yonatankarp.reroll.application.usecase.RestartRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.SettingsForService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.UndoAnswerService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.ui.audio.Speaker
import com.yonatankarp.reroll.ui.audio.openSpeaker
import com.yonatankarp.reroll.ui.preferences.Preferences
import com.yonatankarp.reroll.ui.table.RunCases
import com.yonatankarp.reroll.ui.update.UpdateCases
import com.yonatankarp.reroll.yaml.art.FilePictureSource
import com.yonatankarp.reroll.yaml.sound.FileSoundSource
import kotlinx.coroutines.Dispatchers
import java.nio.file.Path
import kotlin.coroutines.CoroutineContext

/**
 * The game's screens over the adventures [storage] ships ([shippedAdventures]), their pictures and recordings read from it, each
 * run started from the next of [seeds] and saved as files in [saves]; the title the window wears is sent to [onTitle],
 * and whether closing the window now would lose where a run stands to [onUnkept]; each screen works on [worker], off
 * the thread that draws. The player's [preferences] are the frame's to start from, each change sent up
 * ([onPreferences]), and the game is heard on the speakers [speakers] opens. An installed game is offered a newer
 * release through [updates], and [onHandedOver] is told once its installer runs. Nothing moves while the system asks
 * for less motion ([still]).
 */
@Composable
fun Desktop(
    storage: Path,
    seeds: SeedSource,
    saves: Path,
    onTitle: (String?) -> Unit = {},
    onUnkept: (Boolean) -> Unit = {},
    worker: CoroutineContext = Dispatchers.Default,
    preferences: Preferences = Preferences(),
    onPreferences: (Preferences) -> Unit = {},
    speakers: (fill: (frames: Int) -> FloatArray) -> Speaker? = ::openSpeaker,
    updates: UpdateCases? = null,
    onHandedOver: () -> Unit = {},
    still: Boolean = false,
) {
    val content = remember(storage) { shippedAdventures(storage) }
    val store = remember(saves) { FileSaveStore(saves) }
    val runs = remember(storage, content, seeds, store) {
        val starts = StartRunService(content, seeds, autosave = null)
        // One autosave for every answer and every one taken back, so its pruning and its one write at a time cover both.
        val autosave = AutosaveService(store)
        RunCases(
            startRun = starts,
            loadRun = LoadRunService(content, store),
            answerDecision = AnswerDecisionService(autosave),
            saveRun = SaveRunService(store),
            restartRun = RestartRunService(starts),
            readPicture = ReadPictureService(FilePictureSource(storage)),
            readSound = ReadSoundService(FileSoundSource(storage)),
            undoAnswer = UndoAnswerService(autosave),
        )
    }
    ReRoll(
        remember(content) { ListAdventuresService(content) },
        remember(content) { SettingsForService(content) },
        remember(content, store) { ListSavesService(content, store) },
        remember(store) { DeleteSaveService(store) },
        runs,
        onTitle = onTitle,
        onUnkept = onUnkept,
        worker = worker,
        preferences = preferences,
        onPreferences = onPreferences,
        still = still,
        speakers = speakers,
        updates = updates,
        onHandedOver = onHandedOver,
        backTakesSteps = false,
    )
}
