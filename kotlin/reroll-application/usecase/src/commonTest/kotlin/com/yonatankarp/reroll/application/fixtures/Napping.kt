package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * A view of d6 that words everything as the chronicle does, and shows the nap in full at the camp: an hour's nap
 * pictured as a short rest, after which the hero would have a point more luck than now. Any other rest it shows plainly.
 */
internal object Napping : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Chronicle {
    override fun rest(option: Option.Id, state: D6State): Rest? = if (option == NAP) {
        Rest("Nap", "1 hour", Icon.ShortRest, listOf("The hero, with ${(state.luck[ActorId.PLAYER] ?: 0L) + 1} luck"))
    } else {
        null
    }

    /** The nap, as a scene offers it. */
    val NAP = Option.Id("rest:nap")
}
