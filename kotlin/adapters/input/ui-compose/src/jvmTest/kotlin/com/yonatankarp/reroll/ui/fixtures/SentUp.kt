package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.ui.table.PlayIntents

/** The game screen's acts, each sent to the function given for it, as a test watches them come up. */
class SentUp(
    private val onChoose: (ChoiceGroup.Choice) -> Unit,
    private val onEndHere: () -> Unit,
    private val onPlayAgain: () -> Unit,
    private val onParty: () -> Unit,
    private val onClose: () -> Unit,
) : PlayIntents {
    override fun choose(choice: ChoiceGroup.Choice) = onChoose(choice)

    override fun endHere() = onEndHere()

    override fun playAgain() = onPlayAgain()

    override fun openParty() = onParty()

    override fun close() = onClose()
}
