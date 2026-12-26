package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.content.RestartRun
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.sound.ReadSound
import com.yonatankarp.reroll.application.usecase.ReadPictureService
import com.yonatankarp.reroll.application.usecase.SettingsForService
import com.yonatankarp.reroll.application.usecase.UndoAnswerService
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.ui.frame.PictureCache
import com.yonatankarp.reroll.ui.library.LibraryCases
import com.yonatankarp.reroll.ui.preferences.Preferences
import com.yonatankarp.reroll.ui.shelf.ContentCases
import com.yonatankarp.reroll.ui.store.StoreCases
import com.yonatankarp.reroll.ui.table.RunCases
import com.yonatankarp.reroll.ui.update.UpdateCases
import kotlinx.datetime.TimeZone
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/** The pace a house's rules play at, steady unless chosen: a rule system's setting of three options. */
val PACE = SystemSetting(
    SystemSetting.Id("pace"), "Pace",
    listOf(Option(Option.Id("slow"), "Slow"), Option(Option.Id("steady"), "Steady"), Option(Option.Id("swift"), "Swift")),
    Option.Id("steady"),
)

/** Whether the house's rules send omens, none unless chosen: a setting of two options. */
val OMENS = SystemSetting(
    SystemSetting.Id("omens"), "Omens",
    listOf(Option(Option.Id("none"), "None"), Option(Option.Id("some"), "Some")),
    Option.Id("none"),
)

/**
 * D&D's Difficulty as its rules offer it, Normal unless chosen; the headless LevelUpHitPointsOnDndTest checks the live
 * rules offer these words.
 */
val DND_DIFFICULTY = SystemSetting(
    SystemSetting.Id("difficulty"), "Difficulty",
    listOf(Option(Option.Id("story"), "Story"), Option(Option.Id("normal"), "Normal"), Option(Option.Id("hard"), "Hard")),
    Option.Id("normal"),
)

/** D&D's Hit Points at level up as its rules offer it, the average unless chosen, as [DND_DIFFICULTY] is checked. */
val DND_LEVEL_UP_HP = SystemSetting(
    SystemSetting.Id("levelUpHp"), "Hit Points at level up",
    listOf(Option(Option.Id("average"), "Average"), Option(Option.Id("roll"), "Roll"), Option(Option.Id("ask"), "Ask each time")),
    Option.Id("average"),
)

/** The game's own settings for the adventures on a bookcase whose rule system asks for [settings], the cards aside. */
fun theSettings(vararg settings: SystemSetting): SettingsFor = SettingsForService(Bookcase(emptyList(), settings.toList()))

/** The game's own settings for adventures none of which can be opened, as [adventures] names them. */
fun noSettingsFor(vararg adventures: String): SettingsFor =
    SettingsForService(Bookcase(emptyList(), refused = adventures.map(PluginId::of).toSet()))

/** The game's own reading of the pictures the tests' gallery holds. */
fun theGallery(gallery: Gallery = Gallery()): ReadPicture = ReadPictureService(gallery)

/** The pictures the tests' gallery holds, decoded once and kept, as the game's screens share them. */
fun thePictures(gallery: Gallery = Gallery()): PictureCache = PictureCache(theGallery(gallery))

/**
 * The use cases of the tests' runs: started through [starts], all on the old road, answered through [answers], saved,
 * loaded and listed in [chest], started again through [restarts], their pictures read through [pictures], their
 * recordings through [sounds], and their last answer taken back by the session itself, each answer and each taking
 * back kept by [autosave], the chest unless given.
 */
fun theRuns(
    starts: StartRun = WatchedStarts(),
    answers: AnswerDecision = WatchedAnswers(),
    chest: Chest = Chest(),
    restarts: RestartRun = WatchedRestarts(),
    pictures: ReadPicture = theGallery(),
    sounds: ReadSound = Recordings(),
    autosave: Autosave = chest,
) = RunCases(starts, chest, AutosavedIn(answers, autosave), chest, restarts, pictures, sounds, UndoAnswerService(autosave))

/**
 * The game in its screens, over [listing], with [settings] for each adventure, the tests' gallery of covers, and its
 * runs started through [starts], all on the old road, answered through [answers], kept in [chest] and started again
 * through [restarts], at an hour past noon in UTC, the window's title sent to [onTitle], and whether closing it would
 * lose a run to [onUnkept]; the player's [preferences] to start from, each change sent to [onPreferences]; an update
 * looked for and installed through [updates], none unless given; a
 * content folder offered through [content], none unless given; a book library offered through [library], none unless given; the
 * screens' work done on [worker], on the thread that draws unless given, so the test's own waits for the screen to
 * settle cover it, whatever the machine's load; drawn by day unless [dark], whatever the system's scheme; moving
 * unless the system asks for less motion ([still]); the platform's back taking a step of making a hero back as a
 * phone's does, unless not [backTakesSteps], as a desktop's Esc.
 */
@Composable
fun TheGame(
    listing: ListAdventures,
    settings: SettingsFor = theSettings(),
    pictures: ReadPicture = theGallery(),
    starts: StartRun = remember { WatchedStarts() },
    answers: AnswerDecision = remember { WatchedAnswers() },
    chest: Chest = remember { Chest() },
    restarts: RestartRun = remember { WatchedRestarts() },
    onTitle: (String?) -> Unit = {},
    onUnkept: (Boolean) -> Unit = {},
    preferences: Preferences = Preferences(),
    onPreferences: (Preferences) -> Unit = {},
    updates: UpdateCases? = null,
    content: ContentCases? = null,
    store: StoreCases? = null,
    library: LibraryCases? = null,
    worker: CoroutineContext = EmptyCoroutineContext,
    dark: Boolean = false,
    still: Boolean = false,
    backTakesSteps: Boolean = true,
) {
    ReRoll(
        listing, settings, chest, chest.deleteSave, theRuns(starts, answers, chest, restarts, pictures), StoppedClock(), TimeZone.UTC,
        onTitle, onUnkept, worker, preferences = preferences, onPreferences = onPreferences, updates = updates,
        content = content, store = store, library = library, dark = dark, still = still, backTakesSteps = backTakesSteps,
    )
}

/** The game in its screens, over [listing], drawn in the scheme the system is in, the rest as [TheGame] has it. */
@Composable
fun TheGameAsTheSystemShowsIt(listing: ListAdventures) {
    val chest = remember { Chest() }
    ReRoll(listing, theSettings(), chest, chest.deleteSave, theRuns(chest = chest), StoppedClock(), TimeZone.UTC)
}
