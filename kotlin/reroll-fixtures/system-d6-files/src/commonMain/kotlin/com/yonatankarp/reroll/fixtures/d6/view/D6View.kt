package com.yonatankarp.reroll.fixtures.d6.view

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending

/**
 * What d6 shows of its runs: nothing of its own. It has no words for what happens, no sheets, no deaths, no cards,
 * shops, creation or rolls, and lists each decision's options as one plain list, as they are offered, with no small
 * print.
 */
object D6View : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> {
    override fun line(occurrence: Occurrence<LuckChanged>, before: D6State): String? = null

    override fun choices(pending: Pending<D6Frame, ChooseCost>, state: D6State): List<ChoiceGroup> {
        val options = when (pending) {
            is Pending.OfStory -> pending.decision.options
            is Pending.OfSystem -> pending.decision.options
        }
        return listOf(ChoiceGroup(null, options.map(::plain)))
    }

    override fun party(state: D6State): List<Sheet> = emptyList()

    override fun playerDied(state: D6State): Boolean = false

    private fun plain(option: Option): ChoiceGroup.Choice = ChoiceGroup.Choice(option.id, option.label, null)
}
