package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.holderScope
import kotlin.time.Clock

/**
 * A run of [adventure], begun as [opening] says, as the frame shows it: its holder over [cases], the player's saves
 * named by the time [clock] says, drawn at the frame's width class, sending up the way back to the menu ([onMenu]).
 * The platform's back (a gesture, the Back button, Esc on desktop) asks first while the story goes on and where it
 * stands is not kept in a save: Keep playing is the answer to prefer. The window's title names the adventure and the
 * scene the story stands in ([onTitle]), and names none again once the run is left.
 */
@Composable
fun PlayRoute(
    adventure: AdventureCard,
    opening: Opening,
    cases: RunCases,
    clock: Clock,
    onTitle: (String?) -> Unit,
    onMenu: () -> Unit,
) {
    val scope = holderScope()
    val holder = viewModel { PlayHolder(adventure, opening, cases, scope(), clock = clock) }
    val screen by holder.screen.collectAsState()
    val title = listOfNotNull(adventure.title, screen.page?.title).joinToString(" — ")
    DisposableEffect(title) {
        onTitle(title)
        onDispose { onTitle(null) }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = screen.underWay && !screen.kept,
        onBackCompleted = holder::leave,
    )
    Play(screen, LocalWidthClass.current, holder, onMenu)
}
