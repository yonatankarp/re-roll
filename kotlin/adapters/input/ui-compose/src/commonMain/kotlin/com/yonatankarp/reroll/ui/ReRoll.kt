package com.yonatankarp.reroll.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.ui.frame.Frame
import com.yonatankarp.reroll.ui.frame.Route
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.shelf.SetupRoute
import com.yonatankarp.reroll.ui.shelf.ShelfRoute
import com.yonatankarp.reroll.ui.table.PlayRoute

/**
 * The game's screens in the book's look, driven through the use cases given: the shelf of [listAdventures] first, its
 * covers read through [readPicture], then the setup of the adventure picked, with the settings [settingsFor] offers,
 * then its run, started through [startRun] and played through [answerDecision]. A run's way back leads to the shelf.
 * The title a window would wear, the adventure and its scene during a run, none elsewhere, is sent up ([onTitle]).
 */
@Composable
fun ReRoll(
    listAdventures: ListAdventures,
    settingsFor: SettingsFor,
    readPicture: ReadPicture,
    startRun: StartRun,
    answerDecision: AnswerDecision,
    onTitle: (String?) -> Unit = {},
) {
    BookTheme {
        Frame(Route.Shelf) { navigation ->
            composable<Route.Shelf> {
                ShelfRoute(listAdventures, readPicture) { navigation.navigate(Route.Setup.of(it)) { launchSingleTop = true } }
            }
            composable<Route.Setup> { entry ->
                val setup = entry.toRoute<Route.Setup>()
                SetupRoute(
                    setup.card, settingsFor, readPicture,
                    onBegin = { chosen -> navigation.navigate(Route.Play.of(setup, chosen)) { popUpTo<Route.Shelf>() } },
                    onBack = { navigation.navigateUp() },
                )
            }
            composable<Route.Play> { entry ->
                val play = entry.toRoute<Route.Play>()
                PlayRoute(play.card, play.chosen, startRun, answerDecision, readPicture, onTitle) {
                    navigation.popBackStack<Route.Shelf>(inclusive = false)
                }
            }
        }
    }
}
