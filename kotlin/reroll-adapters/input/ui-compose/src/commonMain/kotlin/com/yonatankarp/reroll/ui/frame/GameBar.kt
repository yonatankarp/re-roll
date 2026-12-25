package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The bar during a run, as the game screen gives it: the [player]'s vitals; whether a hero is being made ([making]), when the
 * bar has only Back, the [steps] of the making, each going to it by [onStep], and Menu, Back going first back to every
 * way in where the player looks past them ([lookBack]); whether a page is [shown], without which nothing but Menu is pressed; whether the party
 * has sheets to open ([party]), the scene offers a rest ([rests]), the last choice can be taken back ([undoable]) and
 * the story goes on, to be saved or started again ([underWay]), or ended in the hero's death ([fallen]); what of the bar is [open] over the page; where its
 * presses go ([intents]), the way to the saved games, from which Back returns to the run ([onSaves]), and the way to
 * leave for the menu ([onLeave]), asking first where the run would be lost; and, while a fight goes on, whether its
 * board is shown alone ([map]), none outside a fight; and the credit the run's content asks to be given ([credits]), shown in
 * the Menu's About; and the player's [portrait] in their medallion, read from their sheet's picture, none without one.
 */
data class GameBar(
    val player: Sheet?,
    val making: Boolean,
    val shown: Boolean,
    val party: Boolean,
    val rests: Boolean,
    val undoable: Boolean,
    val underWay: Boolean,
    val fallen: Boolean = false,
    val open: Opened?,
    val intents: BarIntents,
    val onSaves: () -> Unit,
    val onLeave: () -> Unit,
    val steps: List<Creation.Step> = emptyList(),
    val onStep: (Option.Id) -> Unit = {},
    val lookBack: (() -> Unit)? = null,
    val map: Boolean? = null,
    val credits: List<String> = emptyList(),
    val undoForbidden: Boolean = false,
    val portrait: ImageBitmap? = null,
) {
    /** What of the bar is open over the page: the camp, a drawer, the Menu or the phone's More. */
    enum class Opened { Camp, Party, Journal, Menu, More }

    /**
     * The way back while a hero is made: back to every way in from past them, else the last step taken back while it
     * can be, else leaving as Menu leaves.
     */
    fun back() = lookBack?.invoke() ?: if (undoable) intents.undo() else onLeave()
}
