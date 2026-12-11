package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.moment.ShopTab
import com.yonatankarp.reroll.ui.table.PlayIntents
import com.yonatankarp.reroll.ui.table.PlayScreen

/** The game screen's acts, each sent to the function given for it, as a test watches them come up. */
class SentUp(
    private val onChoose: (ChoiceGroup.Choice) -> Unit,
    private val onEndHere: () -> Unit,
    private val onPlayAgain: () -> Unit,
    private val onParty: () -> Unit,
    private val onClose: () -> Unit,
    private val onSave: () -> Unit = {},
    private val onRestart: () -> Unit = {},
    private val onStartAgain: () -> Unit = {},
    private val onJournal: () -> Unit = {},
    private val onTab: (PlayScreen.JournalTab) -> Unit = {},
    private val onPick: (Option.Id) -> Unit = {},
    private val onLook: (Making) -> Unit = {},
    private val onDetails: (Creation.Choice) -> Unit = {},
    private val onSheet: (ActorId) -> Unit = {},
    private val onAnswer: (Sheet.Answer) -> Unit = {},
    private val onWares: (ShopTab) -> Unit = {},
) : PlayIntents {
    override fun choose(choice: ChoiceGroup.Choice) = onChoose(choice)

    override fun endHere() = onEndHere()

    override fun playAgain() = onPlayAgain()

    override fun toggleParty() = onParty()

    override fun toggleJournal() = onJournal()

    override fun showTab(tab: PlayScreen.JournalTab) = onTab(tab)

    override fun save() = onSave()

    override fun restart() = onRestart()

    override fun startAgain() = onStartAgain()

    // Leaving is the route's to test, through the holder; the page alone only sends it up.
    override fun leave() = Unit

    override fun close() = onClose()

    override fun pick(option: Option.Id) = onPick(option)

    override fun lookAt(making: Making) = onLook(making)

    override fun showDetails(choice: Creation.Choice) = onDetails(choice)

    override fun showSheet(actor: ActorId) = onSheet(actor)

    override fun giveAnswer(answer: Sheet.Answer) = onAnswer(answer)

    override fun showWares(tab: ShopTab) = onWares(tab)
}
