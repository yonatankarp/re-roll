package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A view of d6 that words everything as the chronicle does but the lucky charm, which it words in its own way, as a
 * rule system's view words what the rules label only by ids.
 */
internal object Rubbing : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Chronicle {
    override fun choices(pending: Pending<D6Frame, ChooseCost>, state: D6State): List<ChoiceGroup> =
        Chronicle.choices(pending, state).map { group ->
            ChoiceGroup(group.title, group.choices.map { if (it.option == RUB) it.copy(label = WORDS) else it }, group.note)
        }

    /** The charm rubbed, as a scene offers it. */
    private val RUB = Option.Id("rub:charm")

    /** The words this view draws the charm rubbed in. */
    const val WORDS = "The hero rubs the lucky charm"
}
