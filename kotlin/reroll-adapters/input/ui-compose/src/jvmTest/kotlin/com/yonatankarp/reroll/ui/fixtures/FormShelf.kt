package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.print.FindOfficialSheet

/**
 * A content folder looked in for the official sheet, holding it as [kept] says each time it is looked in, the last
 * again once they run out; or, where it [fails], throwing those words instead.
 */
class FormShelf(private vararg val kept: Boolean, private val fails: String? = null) : FindOfficialSheet {
    private var looks = 0

    override fun invoke(): Boolean {
        fails?.let { throw IllegalStateException(it) }
        return kept[minOf(looks++, kept.lastIndex)]
    }
}
