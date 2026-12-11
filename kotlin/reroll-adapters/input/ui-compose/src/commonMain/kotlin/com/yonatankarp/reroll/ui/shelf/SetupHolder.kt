package com.yonatankarp.reroll.ui.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.Offered
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.frame.CANT_OPEN
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.bitmap
import com.yonatankarp.reroll.ui.frame.told
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Holds the [screen] of a new run's setup of [adventure]: opening at first, then the settings [settingsFor] offers,
 * each at its default, then the cover, read through [readPicture]; each in [scope], on [worker], off the thread that
 * draws. Where asking for the settings throws, the setup has failed, until the player tries again ([retry]). The
 * player's choices are kept here until the run begins.
 */
class SetupHolder(
    private val adventure: AdventureCard,
    private val settingsFor: SettingsFor,
    private val readPicture: ReadPicture,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
) : ViewModel(scope) {
    private val shown = MutableStateFlow(SetupScreen(adventure))

    private var attempts = 0

    val screen: StateFlow<SetupScreen> = shown.asStateFlow()

    init {
        open(readTheCover = true)
    }

    private fun open(readTheCover: Boolean) {
        viewModelScope.launch {
            val offer = told({ said -> SetupScreen.Offer.Failed(Notice(CANT_OPEN, listOf(said)), attempts) }) {
                when (val offered = withContext(worker) { settingsFor(adventure.id) }) {
                    is Offered.Settings ->
                        SetupScreen.Offer.Settings(offered.settings, offered.settings.associate { it.id to it.default })
                    is Offered.Refused -> SetupScreen.Offer.Refused(Notice(CANT_OPEN, offered.issues.map(Issue::toString)))
                }
            }
            shown.update { it.copy(offer = offer) }
            if (!readTheCover) return@launch
            val cover = adventure.cover?.let { withContext(worker) { readPicture.bitmap(it) } }
            shown.update { it.copy(cover = cover) }
        }
    }

    /** Opens the adventure again once opening it has failed; a second press while it opens does nothing. */
    fun retry() {
        if (shown.value.offer !is SetupScreen.Offer.Failed) return
        attempts++
        shown.update { it.copy(offer = SetupScreen.Offer.Opening) }
        open(readTheCover = false)
    }

    /** Chooses [option] for the [setting]. */
    fun choose(setting: SystemSetting.Id, option: Option.Id) {
        shown.update { screen ->
            when (val offer = screen.offer) {
                SetupScreen.Offer.Opening, is SetupScreen.Offer.Refused, is SetupScreen.Offer.Failed -> screen
                is SetupScreen.Offer.Settings -> screen.copy(offer = offer.copy(chosen = offer.chosen + (setting to option)))
            }
        }
    }
}
