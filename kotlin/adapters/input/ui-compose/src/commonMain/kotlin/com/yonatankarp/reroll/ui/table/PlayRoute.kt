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
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.holderScope

/**
 * A run of [adventure] with the options [settings] chose, as the frame shows it: its holder over [startRun],
 * [answerDecision] and [readPicture], drawn at the frame's width class, sending up the way back to the menu
 * ([onMenu]). The platform's back (a gesture, the Back button, Esc on desktop) asks first while the story goes on,
 * since a run is not kept yet: Keep playing is the answer to prefer. The window's title names the adventure and the
 * scene the story stands in ([onTitle]), and names none again once the run is left.
 */
@Composable
fun PlayRoute(
    adventure: AdventureCard,
    settings: Map<SystemSetting.Id, Option.Id>,
    startRun: StartRun,
    answerDecision: AnswerDecision,
    readPicture: ReadPicture,
    onTitle: (String?) -> Unit,
    onMenu: () -> Unit,
) {
    val scope = holderScope()
    val holder = viewModel { PlayHolder(adventure, settings, startRun, answerDecision, readPicture, scope()) }
    val screen by holder.screen.collectAsState()
    val title = listOfNotNull(adventure.title, screen.page?.title).joinToString(" — ")
    DisposableEffect(title) {
        onTitle(title)
        onDispose { onTitle(null) }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = screen.underWay,
        onBackCompleted = holder::leave,
    )
    Play(screen, LocalWidthClass.current, holder, onMenu)
}
