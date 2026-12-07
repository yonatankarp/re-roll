package com.yonatankarp.reroll.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.content.ReadPicture
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.ui.frame.Frame
import com.yonatankarp.reroll.ui.frame.Route
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.shelf.SetupRoute
import com.yonatankarp.reroll.ui.shelf.ShelfRoute

/**
 * The game's screens in the book's look, driven through the use cases given: the shelf of [listAdventures] first, its
 * covers read through [readPicture], then the setup of the adventure picked, with the settings [settingsFor] offers.
 * Begin starts nothing yet: the game screen that plays the run comes next.
 */
@Composable
fun ReRoll(listAdventures: ListAdventures, settingsFor: SettingsFor, readPicture: ReadPicture) {
    BookTheme {
        Frame(Route.Shelf) { navigation ->
            composable<Route.Shelf> {
                ShelfRoute(listAdventures, readPicture) { navigation.navigate(Route.Setup.of(it)) { launchSingleTop = true } }
            }
            composable<Route.Setup> { entry ->
                SetupRoute(entry.toRoute<Route.Setup>().card, settingsFor, readPicture, onBegin = {}, onBack = { navigation.navigateUp() })
            }
        }
    }
}
