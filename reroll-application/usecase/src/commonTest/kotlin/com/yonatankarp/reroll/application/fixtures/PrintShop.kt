package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.Printer

/** A printer that keeps each sheet it is handed, with the place its pages name, in the order handed. */
internal class PrintShop : Printer {
    val printed = mutableListOf<Pair<Sheet, String>>()

    override fun print(sheet: Sheet, place: String) {
        printed += sheet to place
    }
}
