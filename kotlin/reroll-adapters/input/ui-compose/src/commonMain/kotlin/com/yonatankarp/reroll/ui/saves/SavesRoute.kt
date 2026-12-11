package com.yonatankarp.reroll.ui.saves

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.holderScope
import kotlinx.datetime.TimeZone
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/**
 * The saved games as the frame shows them: their holder over [listSaves], [deleteSave] and [readPicture], each save's
 * time told by [clock] in [zone], its work done on [worker], the autosave of the run [playing] marked when opened from
 * one, drawn at the frame's width class, sending up the save to load ([onLoad]) and the way back ([onBack]), to the run
 * when opened from one ([fromARun]), else to the menu.
 */
@Composable
fun SavesRoute(
    listSaves: ListSaves,
    deleteSave: DeleteSave,
    readPicture: ReadPicture,
    clock: Clock,
    zone: TimeZone,
    worker: CoroutineContext,
    onLoad: (SaveEntry.Loadable) -> Unit,
    onBack: () -> Unit,
    playing: Session? = null,
    fromARun: Boolean = false,
) {
    val scope = holderScope()
    val holder = viewModel { SavesHolder(listSaves, deleteSave, readPicture, scope(), worker, clock, zone, playing) }
    val screen by holder.screen.collectAsState()
    Saves(screen, LocalWidthClass.current, holder::select, onLoad, holder::askToDelete, holder::keep, holder::delete, onBack, holder::retry, fromARun)
}
