package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.PictureCache
import com.yonatankarp.reroll.ui.frame.holderScope
import kotlinx.datetime.TimeZone
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/**
 * The shelf as the frame shows it: its holder over [listAdventures], [pictures] and [listSaves], the saves listed
 * afresh each time the shelf is shown, the one to continue told by when it was kept as [clock] and [zone] have it,
 * its work done on [worker], drawn at the frame's width class, sending up the adventure picked ([onPick]), the save to continue ([onContinue]) and
 * the way to the saved games ([onSaves]). Where the game has a content folder, its [content] cases are offered on the
 * shelf, and where it has a Store, the way to it ([onStore]), and where it has a book library, the way to it ([onLibrary]). The adventures are listed again once for each time the
 * Store was left ([storeLeft]), which may have installed some, and whether the window is the player's is told to the holder, which lists the
 * adventures again when it comes back.
 */
@Composable
fun ShelfRoute(
    listAdventures: ListAdventures,
    pictures: PictureCache,
    listSaves: ListSaves,
    clock: Clock,
    zone: TimeZone,
    worker: CoroutineContext,
    onPick: (AdventureCard) -> Unit,
    onContinue: (ListedSave.Kept) -> Unit,
    onSaves: () -> Unit,
    content: ContentCases? = null,
    onStore: (() -> Unit)? = null,
    storeLeft: Int = 0,
    onLibrary: (() -> Unit)? = null,
) {
    val scope = holderScope()
    val holder = viewModel { ShelfHolder(listAdventures, pictures, listSaves, scope(), worker, clock, zone, content) }
    val screen by holder.screen.collectAsState()
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(holder) { holder.showSaves() }
    LaunchedEffect(holder, storeLeft) { holder.storeLeft(storeLeft) }
    LaunchedEffect(holder, focused) { holder.windowFocused(focused) }
    Shelf(screen, LocalWidthClass.current, holder::filter, onPick, onContinue, onSaves, holder::retry, holder::openFolder, holder::installZip, onStore, onLibrary)
}
