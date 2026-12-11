package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.creation.CreationIntents
import com.yonatankarp.reroll.ui.moment.ShopTab

/** What the player does on the game screen, sent up from what it draws to whatever holds its state. */
interface PlayIntents : CreationIntents {
    /** Takes [choice], by a press, a tap or its number key. */
    fun choose(choice: ChoiceGroup.Choice)

    /** Takes the choice asked about, ending the adventure there. */
    fun endHere()

    /** Starts the adventure again with the same settings, a new run from a new seed, once it has ended. */
    fun playAgain()

    /** Opens the party's drawer, or puts it away when it is open, by the Party button or Ctrl+I (⌘I on a Mac). */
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

    /** Asks whether to leave the adventure for the menu, by the platform's back or the Menu button. */
    fun leave()

    /** Puts away whatever is open over the page, taking nothing. */
    fun close()

    /** Shows the sheet of [actor] in the party's drawer. */
    fun showSheet(actor: ActorId)

    /** Shows the merchant's wares on [tab], to buy or to sell. */
    fun showWares(tab: ShopTab)

    /** Gives [answer], a row's of a sheet, such as stowing the item it is, to the decision waited on. */
    fun giveAnswer(answer: Sheet.Answer)
}
