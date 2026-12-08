package com.yonatankarp.reroll.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Holds what the shelf tells of an update, its [screen]: quiet until [the check][UpdateCases.check], asked once, finds
 * one, then offered until the player installs it ([install]) or puts it off ([later]), and installed until it is
 * handed over, refused, or [cancelled][cancel]. A check that fails tells nothing, so it never stops the game, and a
 * use case that throws is told as failing. Each use case is called in [scope], on [worker], off the thread that draws.
 */
class UpdateHolder(
    private val cases: UpdateCases,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
) : ViewModel(scope) {
    private val shown = MutableStateFlow<UpdateScreen>(UpdateScreen.Quiet)
    private var installing: Job? = null

    val screen: StateFlow<UpdateScreen> = shown.asStateFlow()

    init {
        viewModelScope.launch {
            when (val checked = told(Checked::Failed) { withContext(worker) { cases.check() } }) {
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
        // Interruptible, so a cancel stops the download where it waits.
        installing = viewModelScope.launch {
            var answered: Installed? = null
            try {
                answered = told(Installed::Failed) { runInterruptible(worker) { cases.install(update).also { answered = it } } }
            } catch (cancelled: CancellationException) {
                // A cancel that came once the installer was started cannot stop it: the game closes as it would have.
                if (answered == Installed.HandedOver) shown.value = UpdateScreen.HandedOver
                throw cancelled
            }
            shown.value = when (val installed = answered) {
                Installed.HandedOver -> UpdateScreen.HandedOver
                Installed.Tampered -> UpdateScreen.Refused(Notice(CANT_UPDATE, listOf(TAMPERED)))
                is Installed.Failed -> UpdateScreen.Refused(Notice(CANT_UPDATE, listOf(installed.said)))
            }
        }
    }

    /** Stops the update being installed, its download let go, and goes back to the shelf; nothing while none is. */
    fun cancel() {
        when (shown.value) {
            is UpdateScreen.Installing -> {
                installing?.cancel()
                shown.value = UpdateScreen.Quiet
            }
            UpdateScreen.Quiet, is UpdateScreen.Offered, is UpdateScreen.Refused, UpdateScreen.HandedOver -> Unit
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

// What a use case throws, past what it tells, is told as [failed], so it never ends the game; a cancel still cancels.
private inline fun <T> told(failed: (String) -> T, work: () -> T): T = try {
    work()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (thrown: Exception) {
    failed(thrown.message ?: thrown.toString())
}

/** The words for an update that was not installed. */
internal const val CANT_UPDATE = "The update couldn't be installed."

/** The detail of an update whose installer did not match the release's signature. */
internal const val TAMPERED = "The installer downloaded isn't the one the release signed, so it wasn't run."
