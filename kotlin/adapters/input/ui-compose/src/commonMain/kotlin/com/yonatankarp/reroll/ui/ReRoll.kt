package com.yonatankarp.reroll.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.composable
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.ui.frame.Frame
import com.yonatankarp.reroll.ui.frame.Route
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.shelf.ShelfRoute

/** The game's screens in the book's look, driven through the use cases given: the shelf of [listAdventures] first. */
@Composable
fun ReRoll(listAdventures: ListAdventures) {
    BookTheme {
        Frame(Route.Shelf) {
            composable<Route.Shelf> { ShelfRoute(listAdventures) }
        }
    }
}
