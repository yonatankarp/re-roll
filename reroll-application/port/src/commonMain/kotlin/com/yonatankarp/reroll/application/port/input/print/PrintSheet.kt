package com.yonatankarp.reroll.application.port.input.print

import com.yonatankarp.reroll.application.port.input.shown.Sheet

/** Puts a sheet of the party on plain paper, to print or keep, each page naming the [place] it was printed from: the adventure, and the scene where there is one. */
interface PrintSheet {
    operator fun invoke(sheet: Sheet, place: String)
}
