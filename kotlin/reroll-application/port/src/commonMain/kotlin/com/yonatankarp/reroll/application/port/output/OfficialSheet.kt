package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.shown.Sheet

/**
 * The rule system's own sheet, a form the player keeps a copy of in their content folder: never bundled with the game
 * nor fetched by it.
 */
interface OfficialSheet {
    /** Whether the player's copy of the form is in their content folder. */
    fun found(): Boolean

    /** Fills the player's copy of the form from [sheet] and hands it on as the [Printer] does a page. */
    fun fill(sheet: Sheet)
}
