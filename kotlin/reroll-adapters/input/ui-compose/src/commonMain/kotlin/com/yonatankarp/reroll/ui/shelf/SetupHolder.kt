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
 * draws. The player's choices are kept here until the run begins.
 */
class SetupHolder(
    adventure: AdventureCard,
    settingsFor: SettingsFor,
    readPicture: ReadPicture,
    scope: CoroutineScope,
    worker: CoroutineContext = Dispatchers.Default,
) : ViewModel(scope) {
    private val shown = MutableStateFlow(SetupScreen(adventure))

    val screen: StateFlow<SetupScreen> = shown.asStateFlow()

    init {
        viewModelScope.launch {
            val offer = when (val offered = withContext(worker) { settingsFor(adventure.id) }) {
                is Offered.Settings ->
                    SetupScreen.Offer.Settings(offered.settings, offered.settings.associate { it.id to it.default })
                is Offered.Refused -> SetupScreen.Offer.Refused(Notice(CANT_OPEN, offered.issues.map(Issue::toString)))
            }
            shown.update { it.copy(offer = offer) }
            val cover = adventure.cover?.let { withContext(worker) { readPicture.bitmap(it) } }
            shown.update { it.copy(cover = cover) }
        }
    }

    /** Chooses [option] for the [setting]. */
    fun choose(setting: SystemSetting.Id, option: Option.Id) {
        shown.update { screen ->
            when (val offer = screen.offer) {
                SetupScreen.Offer.Opening, is SetupScreen.Offer.Refused -> screen
                is SetupScreen.Offer.Settings -> screen.copy(offer = offer.copy(chosen = offer.chosen + (setting to option)))
            }
        }
    }
}
