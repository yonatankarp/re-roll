package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.print.FillOfficialSheet
import com.yonatankarp.reroll.application.port.input.shown.Sheet

/** Filling the official sheet, each sheet it is filled from kept by its title; or, where it [fails], throwing those words instead. */
class Filler(private val fails: String? = null) : FillOfficialSheet {
    val filled = mutableListOf<String>()

    override fun invoke(sheet: Sheet) {
        fails?.let { throw IllegalStateException(it) }
        filled += sheet.title
    }
}
