package com.yonatankarp.reroll.ui.update

import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.ui.frame.Notice

/** What the shelf tells of an update. */
sealed interface UpdateScreen {
    /** Nothing: the check has not answered, found nothing, or failed, or the player put the update off. */
    data object Quiet : UpdateScreen

    /** [The update][update] is offered, and its download page is opened only if the player says so. */
    data class Offered(val update: Update) : UpdateScreen

    /** The player asked for [the update][update]: its download page is being opened. */
    data class Installing(val update: Update) : UpdateScreen

    /** The update could not be got, as [notice] tells. */
    data class Refused(val notice: Notice) : UpdateScreen

    /** The download page is open in the browser. */
    data object HandedOver : UpdateScreen
}
