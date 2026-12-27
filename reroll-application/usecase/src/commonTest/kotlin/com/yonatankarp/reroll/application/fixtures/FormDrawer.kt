package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.OfficialSheet

/** A content folder holding the player's copy of the official form where [kept], keeping each sheet it is filled from. */
internal class FormDrawer(private val kept: Boolean = true) : OfficialSheet {
    val filled = mutableListOf<Sheet>()

    override fun found(): Boolean = kept

    override fun fill(sheet: Sheet) {
        filled += sheet
    }
}
