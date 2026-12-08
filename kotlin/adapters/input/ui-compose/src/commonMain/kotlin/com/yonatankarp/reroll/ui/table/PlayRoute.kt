package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.frame.LocalWidthClass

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
    val scope = rememberCoroutineScope()
    val holder = remember(adventure, settings, startRun, answerDecision, readPicture) {
        PlayHolder(adventure, settings, startRun, answerDecision, readPicture, scope)
    }
    val screen by holder.screen.collectAsState()
    var leaving by remember { mutableStateOf(false) }
    val page = when (val run = screen.run) {
        PlayScreen.Run.Opening, PlayScreen.Run.Refused -> null
        is PlayScreen.Run.Playing -> run.page
    }
    val underWay = page != null && page.closing == null
    val title = listOfNotNull(adventure.title, page?.title).joinToString(" — ")
    DisposableEffect(title) {
        onTitle(title)
        onDispose { onTitle(null) }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = underWay,
        onBackCompleted = { leaving = true },
    )
    Play(screen, LocalWidthClass.current, holder::choose, holder::endHere, holder::keepPlaying, holder::playAgain, onMenu)
    if (leaving) {
        Confirmation(
            "Leave this adventure? It isn't saved, so it can't be taken up again.",
            keep = "Keep playing", leave = "Leave the adventure", onKeep = { leaving = false }, onLeave = onMenu,
        )
    }
}
