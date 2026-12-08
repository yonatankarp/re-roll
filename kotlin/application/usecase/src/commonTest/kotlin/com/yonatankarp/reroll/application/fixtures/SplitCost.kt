package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A view of d6 that words what happens and shows the party as the chronicle does, but draws the cost of winning
 * through under two headings: spending luck under Luck first, then taking time under Time.
 */
internal object SplitCost : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> {
    override fun line(occurrence: Occurrence<LuckChanged>, before: D6State): String? = Chronicle.line(occurrence, before)

    override fun choices(pending: Pending<D6Frame, ChooseCost>, state: D6State): List<ChoiceGroup> = when (pending) {
        is Pending.OfStory -> Chronicle.choices(pending, state)
        is Pending.OfSystem -> {
            val (luck, time) = pending.decision.options.partition { it.id == Cost.SpendLuck.option }
            listOf(
                ChoiceGroup("Luck", luck.map { ChoiceGroup.Choice(it.id, it.label, null) }),
                ChoiceGroup("Time", time.map { ChoiceGroup.Choice(it.id, it.label, null) }),
            )
        }
    }

    override fun party(state: D6State): List<Sheet> = Chronicle.party(state)

    override fun playerDied(state: D6State): Boolean = Chronicle.playerDied(state)
}
