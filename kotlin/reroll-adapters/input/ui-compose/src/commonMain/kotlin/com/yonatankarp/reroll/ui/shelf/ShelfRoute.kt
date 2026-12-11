package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.holderScope
import kotlinx.datetime.TimeZone
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/**
 * The shelf as the frame shows it: its holder over [listAdventures], [readPicture] and [listSaves], the saves listed
 * afresh each time the shelf is shown, the one to continue told by when it was kept as [clock] and [zone] have it,
 * its work done on [worker], drawn at the frame's width class, sending up the adventure picked ([onPick]), the save to continue ([onContinue]) and
 * the way to the saved games ([onSaves]).
 */
@Composable
fun ShelfRoute(
    listAdventures: ListAdventures,
    readPicture: ReadPicture,
    listSaves: ListSaves,
    clock: Clock,
    zone: TimeZone,
    worker: CoroutineContext,
    onPick: (AdventureCard) -> Unit,
    onContinue: (ListedSave.Kept) -> Unit,
    onSaves: () -> Unit,
) {
    val scope = holderScope()
    val holder = viewModel { ShelfHolder(listAdventures, readPicture, listSaves, scope(), worker, clock, zone) }
    val screen by holder.screen.collectAsState()
    LaunchedEffect(holder) { holder.showSaves() }
    Shelf(screen, LocalWidthClass.current, holder::filter, onPick, onContinue, onSaves, holder::retry)
}
