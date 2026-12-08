package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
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
    private val onGive: (Option.Id) -> Unit = {},
    private val onWares: (ShopTab) -> Unit = {},
    private val onDetails: (Creation.Choice) -> Unit = {},
) : PlayIntents {
    override fun choose(choice: ChoiceGroup.Choice) = onChoose(choice)

    override fun give(option: Option.Id) = onGive(option)

    override fun showWares(tab: ShopTab) = onWares(tab)

    override fun openDetails(choice: Creation.Choice) = onDetails(choice)

    override fun endHere() = onEndHere()

    override fun playAgain() = onPlayAgain()

    override fun toggleParty() = onParty()

    override fun toggleJournal() = onJournal()

    override fun showTab(tab: PlayScreen.JournalTab) = onTab(tab)

    override fun save() = onSave()

    override fun restart() = onRestart()

    override fun startAgain() = onStartAgain()

    override fun close() = onClose()
}
