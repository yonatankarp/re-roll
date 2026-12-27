package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.frame.Notice

/**
 * What the setup of a new run shows: the [adventure] as the shelf showed it, its [cover] once read, and what the
 * player is [offer]ed to choose before it begins.
 */
data class SetupScreen(val adventure: AdventureCard, val cover: ImageBitmap? = null, val offer: Offer = Offer.Opening) {
    /** What the player is offered before the run begins. */
    sealed interface Offer {
        /** The adventure is still being opened. */
        data object Opening : Offer

        /** The rule system's [settings], possibly none, and the option [chosen] for each, its default at first. */
        data class Settings(val settings: List<SystemSetting>, val chosen: Map<SystemSetting.Id, Option.Id>) : Offer

        /** The adventure cannot be played, for what [notice] tells the player. */
        data class Refused(val notice: Notice) : Offer

        /**
         * Opening the adventure failed, for what [notice] tells the player, who may try again;
         * [attempt] counts the tries again before it, so a try that fails again is a new failure, told again.
         */
        data class Failed(val notice: Notice, val attempt: Int = 0) : Offer
    }
}
