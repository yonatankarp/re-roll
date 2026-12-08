package com.yonatankarp.reroll.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Holds what the shelf tells of an update, its [screen]: quiet until [the check][UpdateCases.check], asked once, finds
 * one, then offered until the player installs it ([install]) or puts it off ([later]). A check that fails tells
 * nothing, so it never stops the game. Each use case is called in [scope], on [worker], off the thread that draws.
 */
class UpdateHolder(
    private val cases: UpdateCases,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
) : ViewModel(scope) {
    private val shown = MutableStateFlow<UpdateScreen>(UpdateScreen.Quiet)

    val screen: StateFlow<UpdateScreen> = shown.asStateFlow()

    init {
        viewModelScope.launch {
            when (val checked = withContext(worker) { cases.check() }) {
                is Checked.Ready -> shown.value = UpdateScreen.Offered(checked.update)
                Checked.UpToDate, is Checked.Failed -> Unit
            }
        }
    }

    /** Installs the update offered, the player having said so; nothing while none is offered. */
    fun install() {
        val update = when (val screen = shown.value) {
            is UpdateScreen.Offered -> screen.update
            UpdateScreen.Quiet, is UpdateScreen.Installing, is UpdateScreen.Refused, UpdateScreen.HandedOver -> return
        }
        shown.value = UpdateScreen.Installing(update)
        viewModelScope.launch {
            shown.value = when (val installed = withContext(worker) { cases.install(update) }) {
                Installed.HandedOver -> UpdateScreen.HandedOver
                Installed.Tampered -> UpdateScreen.Refused(Notice(CANT_UPDATE, listOf(TAMPERED)))
                is Installed.Failed -> UpdateScreen.Refused(Notice(CANT_UPDATE, listOf(installed.said)))
            }
        }
    }

    /** Puts the update offered, or the notice of one refused, away until the game is next started. */
    fun later() {
        when (shown.value) {
            is UpdateScreen.Offered, is UpdateScreen.Refused -> shown.value = UpdateScreen.Quiet
            UpdateScreen.Quiet, is UpdateScreen.Installing, UpdateScreen.HandedOver -> Unit
        }
    }
}

/** The words for an update that was not installed. */
internal const val CANT_UPDATE = "The update couldn't be installed."

/** The detail of an update whose installer did not match the release's signature. */
internal const val TAMPERED = "The installer downloaded isn't the one the release signed, so it wasn't run."
