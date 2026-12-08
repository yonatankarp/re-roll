package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.ui.frame.LocalWidthClass

/**
 * The shelf as the frame shows it: its holder over [listAdventures] and [readPicture], drawn at the frame's width
 * class, sending up the adventure picked ([onPick]).
 */
@Composable
fun ShelfRoute(listAdventures: ListAdventures, readPicture: ReadPicture, onPick: (AdventureCard) -> Unit) {
    val scope = rememberCoroutineScope()
    val holder = remember(listAdventures, readPicture) { ShelfHolder(listAdventures, readPicture, scope) }
    val screen by holder.screen.collectAsState()
    Shelf(screen, LocalWidthClass.current, holder::filter, onPick)
}
