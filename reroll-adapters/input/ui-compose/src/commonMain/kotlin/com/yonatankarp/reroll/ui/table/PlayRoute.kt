package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.audio.Accompanist
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.frame.GameBar
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.PictureCache
import com.yonatankarp.reroll.ui.frame.holderScope
import com.yonatankarp.reroll.ui.print.PaperHolder
import com.yonatankarp.reroll.ui.print.PaperRow
import com.yonatankarp.reroll.ui.print.PrintCases
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/**
 * A run of [adventure], begun as [opening] says, as the frame shows it: its holder over [cases], its pictures decoded through [pictures], heard through
 * [accompanist] where the game is heard, the player's saves
 * named by the time [clock] says, its work done on [worker], drawn at the frame's width class, sending up the way to the
 * saved games with the run as it stands, opened over it ([onSaves]), and the way back to the menu ([onMenu]).
 * The platform's back (a gesture, the Back button, Esc on desktop), like the Menu's Back to the menu, asks first while the
 * story goes on and where it stands is not kept in a save: Keep playing is the answer to prefer; while a hero is made
 * it does what the bar's Back does, looking at every way in again from past them and else taking back the last step
 * where it can, unless it takes no steps back ([backTakesSteps] false: a desktop's, which is Esc, as it is wherever the
 * keyboard's focus is, or none), and then leaves from a later step. The window's title names the adventure and the
 * scene the story stands in ([onTitle]), and names none again once the run is left. Whether leaving now would lose
 * where the story stands, while it goes on and is not kept, is sent up too ([onUnkept]), and false once it is left for
 * good, not while the saved games are opened over it; and
 * the game's bar, what the frame's bar shows of the run and sends to its holder ([onBar]), and none once the run is left.
 * Where the game puts sheets on paper ([printing]), a sheet in the party's drawer is printed, or the rule system's own
 * sheet filled from it, through a holder of its own, kept by the run's entry.
 */
@Composable
fun PlayRoute(
    adventure: AdventureCard,
    opening: Opening,
    cases: RunCases,
    pictures: PictureCache,
    accompanist: Accompanist?,
    clock: Clock,
    worker: CoroutineContext,
    onTitle: (String?) -> Unit,
    onUnkept: (Boolean) -> Unit,
    onBar: (GameBar?) -> Unit = {},
    onSaves: (Session?) -> Unit = {},
    backTakesSteps: Boolean = true,
    printing: PrintCases? = null,
    onMenu: () -> Unit,
) {
    val scope = holderScope()
    // The run is lost to the window only once its entry is gone, not while the saved games are opened over it.
    val holder = viewModel {
        PlayHolder(adventure, opening, cases, scope(), worker, clock, accompanist, pictures).apply { addCloseable { onUnkept(false) } }
    }
    val screen by holder.screen.collectAsState()
    val title = listOfNotNull(adventure.title, screen.page?.title).joinToString(" — ")
    DisposableEffect(title) {
        onTitle(title)
        onDispose { onTitle(null) }
    }
    val unkept = screen.unkept
    DisposableEffect(unkept) {
        onUnkept(unkept)
        onDispose {}
    }
    // The platform's back and the Menu's Back to the menu leave alike: asked first only while leaving would lose the run.
    // Kept while it does the same, so the bar it is handed to stays the same bar.
    val menu by rememberUpdatedState(onMenu)
    val leave = remember(unkept) { { if (unkept) holder.leave() else menu() } }
    val saves by rememberUpdatedState(onSaves)
    val toTheSaves = remember(holder) { { saves(holder.toTheSaves()) } }
    val toTheWaysIn = remember(holder) { { holder.lookAt(Making.AllWaysIn) } }
    val bar = screen.bar(holder, toTheSaves, holder::pick, toTheWaysIn, leave)
    DisposableEffect(bar) {
        onBar(bar)
        onDispose { onBar(null) }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = {
            when {
                !bar.making -> leave()
                backTakesSteps -> bar.back()
                else -> bar.lookBack?.invoke() ?: leave()
            }
        },
    )
    val width = LocalWidthClass.current
    val paper = printing?.let { cases ->
        val papers = viewModel { PaperHolder(cases, adventure.title, scope(), worker) }
        val shown by papers.paper.collectAsState()
        val row: @Composable (Sheet) -> Unit = { sheet -> PaperRow(shown, sheet, cases.way, width, papers::look, { printed -> papers.print(printed, screen.page?.title) }, papers::fill) }
        row
    } ?: {}
    Play(screen, width, holder, onMenu, leave, paper)
}
