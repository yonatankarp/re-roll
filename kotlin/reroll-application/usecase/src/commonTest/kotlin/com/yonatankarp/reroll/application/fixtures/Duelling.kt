package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A view of d6 that words, gathers and shows the party as the chronicle does, and draws the duel from the state alone,
 * answering nothing of the decision asked on its board, as a system that does not need it.
 */
internal object Duelling : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> {
    override fun line(occurrence: Occurrence<LuckChanged>, before: D6State): String? = Chronicle.line(occurrence, before)

    override fun choices(pending: Pending<D6Frame, ChooseCost>, state: D6State): List<ChoiceGroup> = Chronicle.choices(pending, state)

    override fun party(state: D6State): List<Sheet> = Chronicle.party(state)

    override fun playerDied(state: D6State): Boolean = Chronicle.playerDied(state)

    override fun combat(state: D6State): Combat = theDuel(state.luck[ActorId.PLAYER] ?: 0L)
}
