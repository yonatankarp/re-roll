package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * A view of d6 that words and rolls as the chronicle does, and counts the rounds of a fight by the hero's luck: one
 * more than the luck there is, and none while the hero is unlucky; a change of luck is pictured as a success when luck
 * is gained and a failure when it is spent, and nothing else is pictured.
 */
internal object Rounds : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Chronicle {
    override fun icon(occurrence: Occurrence<LuckChanged>, before: D6State): Icon? = when (occurrence) {
        is Occurrence.Own -> if (occurrence.event.by > 0) Icon.Success else Icon.Failure
        is Occurrence.Told -> null
    }

    override fun round(state: D6State): Int? = (state.luck[ActorId.PLAYER] ?: 0L).takeIf { it >= 0 }?.let { it.toInt() + 1 }
}
