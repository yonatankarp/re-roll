package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.print.PrintSheet
import com.yonatankarp.reroll.application.port.input.shown.Sheet

/** Printing sheets, each kept with the place its pages name; or, where it [fails], throwing those words instead. */
class Pressroom(private val fails: String? = null) : PrintSheet {
    val printed = mutableListOf<Pair<String, String>>()

    override fun invoke(sheet: Sheet, place: String) {
        fails?.let { throw IllegalStateException(it) }
        printed += sheet.title to place
    }
}
