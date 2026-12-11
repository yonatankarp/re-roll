package com.yonatankarp.reroll.ui.frame

import com.yonatankarp.reroll.application.port.input.shown.Sheet

/**
 * The bar during a run, as the game screen gives it: the [player]'s vitals; whether a hero is being made ([making]), when the
 * bar has only Back and Menu; whether a page is [shown], without which nothing but Menu is pressed; whether the party
 * has sheets to open ([party]), the scene offers a rest ([rests]), the last choice can be taken back ([undoable]) and
 * the story goes on, to be saved or started again ([underWay]); what of the bar is [open] over the page; where its
 * presses go ([intents]), the way to the saved games, from which Back returns to the run ([onSaves]), and the way to
 * leave for the menu ([onLeave]), asking first where the run would be lost.
 */
data class GameBar(
    val player: Sheet?,
    val making: Boolean,
    val shown: Boolean,
    val party: Boolean,
    val rests: Boolean,
    val undoable: Boolean,
    val underWay: Boolean,
    val open: Opened?,
    val intents: BarIntents,
    val onSaves: () -> Unit,
    val onLeave: () -> Unit,
) {
    /** What of the bar is open over the page: the camp, a drawer, the Menu or the phone's More. */
    enum class Opened { Camp, Party, Journal, Menu, More }

    /** The way back while a hero is made: the last step taken back while it can be, else leaving as Menu leaves. */
    fun back() = if (undoable) intents.undo() else onLeave()
}
