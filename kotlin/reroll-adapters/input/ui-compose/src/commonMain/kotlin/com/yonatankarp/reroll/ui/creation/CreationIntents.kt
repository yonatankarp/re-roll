package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option

/** What the player does while making a character, sent up from what it draws to whatever holds its state. */
interface CreationIntents {
    /** Gives [option], an answer the step shows: a pick, a step to go to, a stepper, a change, the way on or a door's. */
    fun pick(option: Option.Id)

    /** Looks at the ways in as [making] says, answering nothing. */
    fun lookAt(making: Making)

    /** Opens the details of [choice] over the page. */
    fun showDetails(choice: Creation.Choice)
}
