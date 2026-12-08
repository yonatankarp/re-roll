package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup

/** What the player does on the game screen, sent up from what it draws to whatever holds its state. */
interface PlayIntents {
    /** Takes [choice], by a press, a tap or its number key. */
    fun choose(choice: ChoiceGroup.Choice)

    /** Takes the choice asked about, ending the adventure there. */
    fun endHere()

    /** Starts the adventure again with the same settings, a new run from a new seed. */
    fun playAgain()

    /** Opens the party's drawer. */
    fun openParty()

    /** Puts away whatever is open over the page, taking nothing. */
    fun close()
}
