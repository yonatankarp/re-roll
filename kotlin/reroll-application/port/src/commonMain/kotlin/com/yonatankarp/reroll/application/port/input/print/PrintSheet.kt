package com.yonatankarp.reroll.application.port.input.print

import com.yonatankarp.reroll.application.port.input.shown.Sheet

/** Puts a sheet of the party on plain paper, to print or keep, each page naming the adventure it was printed from. */
interface PrintSheet {
    operator fun invoke(sheet: Sheet, adventure: String)
}
