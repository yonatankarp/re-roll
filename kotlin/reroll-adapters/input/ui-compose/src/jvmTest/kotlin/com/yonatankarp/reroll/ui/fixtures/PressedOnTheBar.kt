package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.ui.frame.BarIntents

/** The bar's acts, each kept by its name in [pressed], in the order they come up. */
class PressedOnTheBar : BarIntents {
    val pressed = mutableListOf<String>()

    override fun camp() {
        pressed += REST
    }

    override fun toggleParty() {
        pressed += PARTY
    }

    override fun toggleJournal() {
        pressed += JOURNAL
    }

    override fun save() {
        pressed += SAVE
    }

    override fun toggleMenu() {
        pressed += MENU
    }

    override fun toggleMore() {
        pressed += MORE
    }

    override fun undo() {
        pressed += UNDO
    }

    override fun restart() {
        pressed += RESTART
    }

    override fun showMap() {
        pressed += MAP
    }

    override fun close() {
        pressed += STORY
    }
}
