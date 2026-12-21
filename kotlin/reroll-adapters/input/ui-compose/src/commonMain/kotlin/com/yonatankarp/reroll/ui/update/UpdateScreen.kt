package com.yonatankarp.reroll.ui.update

import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.ui.frame.Notice

/** What the shelf tells of an update. */
sealed interface UpdateScreen {
    /** Nothing: the check has not answered, found nothing, or failed, or the player put the update off. */
    data object Quiet : UpdateScreen

    /** [The update][update] is offered, and installs only if the player says so. */
    data class Offered(val update: Update) : UpdateScreen

    /** The player said to install [the update][update]: its installer is being downloaded and checked. */
    data class Installing(val update: Update) : UpdateScreen

    /** The update was not installed, as [notice] tells. */
    data class Refused(val notice: Notice) : UpdateScreen

    /** The installer is running, so the game closes. */
    data object HandedOver : UpdateScreen
}
