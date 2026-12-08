package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.holderScope

/**
 * The shelf as the frame shows it: its holder over [listAdventures] and [readPicture], drawn at the frame's width
 * class, sending up the adventure picked ([onPick]).
 */
@Composable
fun ShelfRoute(listAdventures: ListAdventures, readPicture: ReadPicture, onPick: (AdventureCard) -> Unit) {
    val scope = holderScope()
    val holder = viewModel { ShelfHolder(listAdventures, readPicture, scope()) }
    val screen by holder.screen.collectAsState()
    Shelf(screen, LocalWidthClass.current, holder::filter, onPick)
}
