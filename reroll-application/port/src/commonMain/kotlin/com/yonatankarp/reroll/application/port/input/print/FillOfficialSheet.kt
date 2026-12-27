package com.yonatankarp.reroll.application.port.input.print

import com.yonatankarp.reroll.application.port.input.shown.Sheet

/** Fills the player's copy of the rule system's own sheet from a sheet of the party, to print or keep. */
interface FillOfficialSheet {
    operator fun invoke(sheet: Sheet)
}
