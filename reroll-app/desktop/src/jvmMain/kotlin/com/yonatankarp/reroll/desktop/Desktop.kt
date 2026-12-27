package com.yonatankarp.reroll.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.AutosaveService
import com.yonatankarp.reroll.application.usecase.ChapterOpeningService
import com.yonatankarp.reroll.application.usecase.DeleteSaveService
import com.yonatankarp.reroll.application.usecase.FillOfficialSheetService
import com.yonatankarp.reroll.application.usecase.FindOfficialSheetService
import com.yonatankarp.reroll.application.usecase.InstallZipService
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.application.usecase.ListBooksService
import com.yonatankarp.reroll.application.usecase.ListSavesService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.OpenContentFolderService
import com.yonatankarp.reroll.application.usecase.PrintSheetService
import com.yonatankarp.reroll.application.usecase.ReadPictureService
import com.yonatankarp.reroll.application.usecase.ReadSectionService
import com.yonatankarp.reroll.application.usecase.ReadSoundService
import com.yonatankarp.reroll.application.usecase.RestartRunService
import com.yonatankarp.reroll.application.usecase.RulingsService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.SettingsForService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.UndoAnswerService
import com.yonatankarp.reroll.installed.BOOKS
import com.yonatankarp.reroll.installed.CONTENT_ROOTS
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.ui.audio.Speaker
import com.yonatankarp.reroll.ui.audio.openSpeaker
import com.yonatankarp.reroll.ui.library.LibraryCases
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.preferences.Preferences
import com.yonatankarp.reroll.ui.print.PaperWay
import com.yonatankarp.reroll.ui.print.PrintCases
import com.yonatankarp.reroll.ui.shelf.ContentCases
import com.yonatankarp.reroll.ui.table.RunCases
import com.yonatankarp.reroll.ui.update.UpdateCases
import com.yonatankarp.reroll.yaml.art.FilePictureSource
import com.yonatankarp.reroll.yaml.install.ZipInstaller
import com.yonatankarp.reroll.yaml.library.FolderLibrary
import com.yonatankarp.reroll.yaml.library.FolderRulingsSource
import com.yonatankarp.reroll.yaml.plugin.Folders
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
 * release through [updates]. Nothing moves while the system asks
 * for less motion ([still]). Where the player has a content folder ([books]), its adventures are on the shelf, read from
 * there when it is [placed] apart from [storage], and the shelf offers to show it and to install a zip in it. The shelf
 * leads to the Store, the player's stores kept beside the saves and their tokens in the system's keychain. A sheet
 * of the party is put on paper as a PDF shown in the system's [viewer], and D&D's own sheet, where the player keeps its
 * form in their content folder, filled and shown there too.
 * The book library reads the shipped rules' libraries and the player's books under the same roots, with the rulings of each,
 * and a run reads there what the books its scenes link mark to be read aloud.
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
    still: Boolean = false,
    books: Path? = null,
    placed: Boolean = false,
    viewer: Viewer = SystemViewer(),
) {
    val apart = remember(books, placed) { if (placed && books != null) mapOf(BOOKS to books) else emptyMap() }
    val folders = remember(storage, apart) { Folders(storage, apart) }
    val content = remember(storage, apart) { shippedAdventures(storage, apart) }
    val store = remember(saves) { FileSaveStore(saves) }
    val library = remember(folders) { FolderLibrary(folders, CONTENT_ROOTS) }
    val runs = remember(storage, content, seeds, store, library) {
        val starts = StartRunService(content, seeds, autosave = null)
        // One autosave for every answer and every one taken back, so its pruning and its one write at a time cover both.
        val autosave = AutosaveService(store)
        RunCases(
            startRun = starts,
            loadRun = LoadRunService(content, store),
            answerDecision = AnswerDecisionService(autosave),
            saveRun = SaveRunService(store),
            restartRun = RestartRunService(starts),
            readPicture = ReadPictureService(FilePictureSource(folders)),
            readSound = ReadSoundService(FileSoundSource(folders)),
            undoAnswer = UndoAnswerService(autosave),
            chapters = ChapterOpeningService(SeenChaptersFile(saves.resolveSibling("seen-chapters"))),
            readSection = ReadSectionService(library),
        )
    }
    // Only here are keys named: a desktop has them, each written as its system writes them.
    val keys = remember { KeyNames(mac = System.getProperty("os.name").startsWith("Mac")) }
    CompositionLocalProvider(LocalKeyNames provides keys) {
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
            content = remember(folders, content, books) {
                books?.let {
                    val folder = DesktopFolder(it)
                    ContentCases(OpenContentFolderService(folder), InstallZipService(folder, ZipInstaller(folders, CONTENT_ROOTS, it), content))
                }
            },
            store = remember(saves, folders, content, books) {
                books?.let { storeCases(saves.resolveSibling("stores"), saves.resolveSibling("store-installs"), ZipInstaller(folders, CONTENT_ROOTS, it), content) }
            },
            printing = remember(books, viewer) {
                val form = OfficialForm(books?.resolve(DND_FORM), viewer, ::dndFormFields)
                PrintCases(PrintSheetService(PdfPrinter(viewer, ::dndPrintout)), FindOfficialSheetService(form), FillOfficialSheetService(form), PaperWay.PrintOrSave)
            },
            library = remember(library) {
                LibraryCases(ListBooksService(library), ReadSectionService(library), RulingsService(FolderRulingsSource(library::folders)))
            },
            backTakesSteps = false,
        )
    }
}
