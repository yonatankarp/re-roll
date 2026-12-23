package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.shown.Sheet

/**
 * A sheet put on paper as the player's system offers it: laid out on plain pages and handed on, a desktop's to its
 * viewer, which prints it or keeps it as a PDF, and a phone's to its own share or print sheet.
 */
interface Printer {
    /** Puts [sheet] on paper, each page naming the [adventure] it was printed from. */
    fun print(sheet: Sheet, adventure: String)
}
