package com.yonatankarp.reroll.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.ui.audio.Speaker
import com.yonatankarp.reroll.ui.audio.accompanied
import com.yonatankarp.reroll.ui.frame.Frame
import com.yonatankarp.reroll.ui.frame.GameBar
import com.yonatankarp.reroll.ui.frame.PictureCache
import com.yonatankarp.reroll.ui.frame.Route
import com.yonatankarp.reroll.ui.library.LibraryCases
import com.yonatankarp.reroll.ui.library.LibraryRoute
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.preferences.Preferences
import com.yonatankarp.reroll.ui.print.PrintCases
import com.yonatankarp.reroll.ui.saves.SavesRoute
import com.yonatankarp.reroll.ui.shelf.ContentCases
import com.yonatankarp.reroll.ui.shelf.SetupRoute
import com.yonatankarp.reroll.ui.shelf.ShelfRoute
import com.yonatankarp.reroll.ui.store.StoreCases
import com.yonatankarp.reroll.ui.store.StoreRoute
import com.yonatankarp.reroll.ui.table.Opening
import com.yonatankarp.reroll.ui.table.PlayRoute
import com.yonatankarp.reroll.ui.table.RunCases
import com.yonatankarp.reroll.ui.update.UpdateCases
import com.yonatankarp.reroll.ui.update.UpdateRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/**
 * The game's screens in the book's look, driven through the use cases given: the shelf of [listAdventures] first, its
 * covers decoded once for every screen through the [runs]' pictures, with the way to the saves [listSaves] lists, to continue the newest or
 * load or throw away ([deleteSave]) any; then the setup of the adventure picked, with the settings [settingsFor]
 * offers; then its run, played through [runs]. A run's way back leads to the shelf, as the saves' does when opened
 * from it. The saves are also opened from a run, its own autosave marked current, and then Back returns to the run as
 * it was left, while a save loaded from there takes the run's place, as one loaded from the shelf does. A save's
 * time is told by [clock] in [zone], and the player's saves are named by it. The title a window would wear, the
 * adventure and its scene during a run, none elsewhere, is sent up ([onTitle]), and whether closing it now would lose
 * where a run stands ([onUnkept]); the top bar is the game's while a run is played. An installed game is offered a newer release over the shelf, never during a run,
 * through [updates], and opens its download page only when the player says so.
 * A game with a content folder offers it on the shelf through [content]: shown, and a zip installed in it. A game with
 * a Store offers it from the shelf through [store], its Back leading to the shelf. A game with a book library offers it
 * on the shelf through [library], opened as its own screen whose Back returns there. A game that puts sheets on paper
 * offers it in a run's party drawer through [printing]. Each screen works on [worker], off the thread that draws. The player's [preferences] are kept as they change, each
 * change sent up ([onPreferences]): the text size the frame scales the text by, and what is heard, on the speakers
 * [speakers] opens, of the runs played. The book is drawn in its [dark] scheme while the system is in its own, and by
 * day otherwise, and with nothing moving where the system asks for less motion ([still]). The platform's back takes a
 * step of making a hero back only where [backTakesSteps]: a phone's Back does, a desktop's Esc never does.
 */
@Composable
fun ReRoll(
    listAdventures: ListAdventures,
    settingsFor: SettingsFor,
    listSaves: ListSaves,
    deleteSave: DeleteSave,
    runs: RunCases,
    clock: Clock = Clock.System,
    zone: TimeZone = TimeZoneContext.System.currentTimeZone(),
    onTitle: (String?) -> Unit = {},
    onUnkept: (Boolean) -> Unit = {},
    worker: CoroutineContext = Dispatchers.Default,
    preferences: Preferences = Preferences(),
    onPreferences: (Preferences) -> Unit = {},
    speakers: (fill: (frames: Int) -> FloatArray) -> Speaker? = { null },
    updates: UpdateCases? = null,
    content: ContentCases? = null,
    store: StoreCases? = null,
    printing: PrintCases? = null,
    library: LibraryCases? = null,
    dark: Boolean = isSystemInDarkTheme(),
    still: Boolean = false,
    backTakesSteps: Boolean = true,
) {
    var kept by remember { mutableStateOf(preferences) }
    val change = { next: Preferences ->
        kept = next
        onPreferences(next)
    }
    // The bar a run being played gives the frame.
    var game by remember { mutableStateOf<GameBar?>(null) }
    // Whether the saves were opened from a run, and the run they were opened from, as the game gave it last.
    var fromARun by remember { mutableStateOf(false) }
    // How many times the Store has been left, so the shelf lists the adventures again once for each: it may have
    // installed some.
    var storeLeft by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf<Session?>(null) }
    val pictures = remember(runs.readPicture) { PictureCache(runs.readPicture) }
    val accompanist = accompanied(speakers, runs.readSound, kept.sound, worker)
    BookTheme(dark, still) {
        Frame(
            Route.Shelf,
            kept.textSize, onTextSize = { change(kept.copy(textSize = it)) },
            kept.sound, onSound = { change(kept.copy(sound = it)) },
            game,
            kept.oddsInWords, onOddsInWords = { change(kept.copy(oddsInWords = it)) },
        ) { navigation ->
            val toTheSaves = { run: Session? ->
                fromARun = true
                playing = run
                navigation.navigate(Route.Saves) { launchSingleTop = true }
            }
            composable<Route.Shelf> {
                ShelfRoute(
                    listAdventures, pictures, listSaves, clock, zone, worker,
                    onPick = { navigation.navigate(Route.Setup.of(it)) { launchSingleTop = true } },
                    onContinue = { navigation.navigate(Route.Load.of(it.adventure, it.name)) { launchSingleTop = true } },
                    onSaves = {
                        fromARun = false
                        playing = null
                        navigation.navigate(Route.Saves) { launchSingleTop = true }
                    },
                    content = content,
                    onStore = store?.let { { navigation.navigate(Route.Store) { launchSingleTop = true } } },
                    storeLeft = storeLeft,
                    onLibrary = library?.let { { navigation.navigate(Route.Library) { launchSingleTop = true } } },
                )
                updates?.let { UpdateRoute(it, worker) }
            }
            store?.let { cases ->
                composable<Route.Store> {
                    DisposableEffect(Unit) { onDispose { storeLeft++ } }
                    StoreRoute(cases, worker, onBack = { navigation.navigateUp() })
                }
            }
            composable<Route.Saves> {
                SavesRoute(
                    listSaves, deleteSave, pictures, clock, zone, worker,
                    onLoad = { navigation.navigate(Route.Load.of(it.adventure, it.name)) { popUpTo<Route.Shelf>() } },
                    onBack = { navigation.navigateUp() },
                    playing = playing,
                    fromARun = fromARun,
                )
            }
            library?.let { cases -> composable<Route.Library> { LibraryRoute(cases, worker, onBack = { navigation.navigateUp() }) } }
            composable<Route.Setup> { entry ->
                val setup = entry.toRoute<Route.Setup>()
                SetupRoute(
                    setup.card, settingsFor, pictures, worker,
                    onBegin = { chosen -> navigation.navigate(Route.Play.of(setup, chosen)) { popUpTo<Route.Shelf>() } },
                    onBack = { navigation.navigateUp() },
                )
            }
            composable<Route.Play> { entry ->
                val play = entry.toRoute<Route.Play>()
                PlayRoute(play.card, Opening.New(play.chosen), runs, pictures, accompanist, clock, worker, onTitle, onUnkept, { game = it }, toTheSaves, backTakesSteps, printing) {
                    navigation.popBackStack<Route.Shelf>(inclusive = false)
                }
            }
            composable<Route.Load> { entry ->
                val load = entry.toRoute<Route.Load>()
                PlayRoute(load.card, Opening.Load(load.name), runs, pictures, accompanist, clock, worker, onTitle, onUnkept, { game = it }, toTheSaves, backTakesSteps, printing) {
                    navigation.popBackStack<Route.Shelf>(inclusive = false)
                }
            }
        }
    }
}
