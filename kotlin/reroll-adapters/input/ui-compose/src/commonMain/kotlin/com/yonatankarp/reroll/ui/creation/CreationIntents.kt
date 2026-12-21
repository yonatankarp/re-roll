package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option

/** What the player does while making a character, sent up from what it draws to whatever holds its state. */
interface CreationIntents {
    /** Gives [option], an answer the step shows: a pick, a step to go to, a stepper, a change, the way on or a door's. */
    fun pick(option: Option.Id)

    /**
     * Gives the hero's name, [text] as typed, then [then], the way on, if given: a name left as it stands, or empty,
     * is not given again, so the hero keeps the name it goes by.
     */
    fun name(text: String, then: Option.Id?)

    /** Keeps [text] as the hero's name typed and not yet given, so a step gone to along the bar gives it first. */
    fun type(text: String)

    /** Looks at the ways in as [making] says, answering nothing. */
    fun lookAt(making: Making)

    /** Opens the details of [choice] over the page. */
    fun showDetails(choice: Creation.Choice)
}
