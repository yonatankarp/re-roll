package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.moment.ShopTab

/** What the player does on the game screen, sent up from what it draws to whatever holds its state. */
interface PlayIntents {
    /** Takes [choice], by a press, a tap or its number key. */
    fun choose(choice: ChoiceGroup.Choice)

    /** Gives [option], drawn on the page outside the numbered choices, as the answer: a ware traded, a stall left, a pick. */
    fun give(option: Option.Id)

    /** Shows the stall's wares under [tab]. */
    fun showWares(tab: ShopTab)

    /** Opens the whole of [choice], a pick of a character's step, in a drawer. */
    fun openDetails(choice: Creation.Choice)

    /** Takes the choice asked about, ending the adventure there. */
    fun endHere()

    /** Starts the adventure again with the same settings, a new run from a new seed, once it has ended. */
    fun playAgain()

    /** Opens the party's drawer, or puts it away when it is open, by the Party button. */
    fun toggleParty()

    /** Opens the journal, or puts it away when it is open, by the Journal button or Ctrl+J (⌘J on a Mac). */
    fun toggleJournal()

    /** Shows the journal's [tab]. */
    fun showTab(tab: PlayScreen.JournalTab)

    /** Saves the run as it stands, by the Save button or Ctrl+S (⌘S on a Mac). */
    fun save()

    /** Asks whether to start the adventure again while the story goes on. */
    fun restart()

    /** Starts the adventure again, as asked, with the same settings from a new seed. */
    fun startAgain()

    /** Puts away whatever is open over the page, taking nothing. */
    fun close()
}
