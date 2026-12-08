package com.yonatankarp.reroll.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.ui.frame.Frame
import com.yonatankarp.reroll.ui.frame.Route
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.saves.SavesRoute
import com.yonatankarp.reroll.ui.shelf.SetupRoute
import com.yonatankarp.reroll.ui.shelf.ShelfRoute
import com.yonatankarp.reroll.ui.table.Opening
import com.yonatankarp.reroll.ui.table.PlayRoute
import com.yonatankarp.reroll.ui.table.RunCases
import com.yonatankarp.reroll.ui.update.UpdateCases
import com.yonatankarp.reroll.ui.update.UpdateRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZone
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/**
 * The game's screens in the book's look, driven through the use cases given: the shelf of [listAdventures] first, its
 * covers read through the [runs]' pictures, with the way to the saves [listSaves] lists, to continue the newest or
 * load or throw away ([deleteSave]) any; then the setup of the adventure picked, with the settings [settingsFor]
 * offers; then its run, played through [runs]. A run's way back leads to the shelf, as the saves' does. A save's
 * time is told by [clock] in [zone], and the player's saves are named by it. The title a window would wear, the
 * adventure and its scene during a run, none elsewhere, is sent up ([onTitle]), and whether closing it now would lose
 * where a run stands ([onUnkept]). An installed game is offered a newer release over the shelf, never during a run,
 * through [updates], and installs it only when the player says so, telling [onHandedOver] once its installer runs.
 * Each screen works on [worker], off the thread that draws.
 */
@Composable
fun ReRoll(
    listAdventures: ListAdventures,
    settingsFor: SettingsFor,
    listSaves: ListSaves,
    deleteSave: DeleteSave,
    runs: RunCases,
    clock: Clock = Clock.System,
    zone: TimeZone = TimeZone.currentSystemDefault(),
    onTitle: (String?) -> Unit = {},
    onUnkept: (Boolean) -> Unit = {},
    worker: CoroutineContext = Dispatchers.Default,
    updates: UpdateCases? = null,
    onHandedOver: () -> Unit = {},
) {
    BookTheme {
        Frame(Route.Shelf) { navigation ->
            composable<Route.Shelf> {
                ShelfRoute(
                    listAdventures, runs.readPicture, listSaves, clock, zone, worker,
                    onPick = { navigation.navigate(Route.Setup.of(it)) { launchSingleTop = true } },
                    onContinue = { navigation.navigate(Route.Load.of(it.adventure, it.name)) { launchSingleTop = true } },
                    onSaves = { navigation.navigate(Route.Saves) { launchSingleTop = true } },
                )
                updates?.let { UpdateRoute(it, worker, onHandedOver) }
            }
            composable<Route.Saves> {
                SavesRoute(
                    listSaves, deleteSave, runs.readPicture, clock, zone, worker,
                    onLoad = { navigation.navigate(Route.Load.of(it.adventure, it.name)) { popUpTo<Route.Shelf>() } },
                    onBack = { navigation.navigateUp() },
                )
            }
            composable<Route.Setup> { entry ->
                val setup = entry.toRoute<Route.Setup>()
                SetupRoute(
                    setup.card, settingsFor, runs.readPicture, worker,
                    onBegin = { chosen -> navigation.navigate(Route.Play.of(setup, chosen)) { popUpTo<Route.Shelf>() } },
                    onBack = { navigation.navigateUp() },
                )
            }
            composable<Route.Play> { entry ->
                val play = entry.toRoute<Route.Play>()
                PlayRoute(play.card, Opening.New(play.chosen), runs, clock, worker, onTitle, onUnkept) {
                    navigation.popBackStack<Route.Shelf>(inclusive = false)
                }
            }
            composable<Route.Load> { entry ->
                val load = entry.toRoute<Route.Load>()
                PlayRoute(load.card, Opening.Load(load.name), runs, clock, worker, onTitle, onUnkept) {
                    navigation.popBackStack<Route.Shelf>(inclusive = false)
                }
            }
        }
    }
}
