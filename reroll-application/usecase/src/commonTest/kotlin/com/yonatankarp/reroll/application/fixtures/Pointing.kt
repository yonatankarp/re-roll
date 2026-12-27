package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A view of d6 that shows all the showcase does, but draws the duel to answer the decision asked: the square beside
 * the hero answers its first option.
 */
internal object Pointing : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Showcase {
    override fun combat(pending: Pending<D6Frame, ChooseCost>, state: D6State): Combat {
        val first = when (pending) {
            is Pending.OfStory -> pending.decision.options.first().id
            is Pending.OfSystem -> pending.decision.options.first().id
        }
        return theDuelAnswering(state.luck[ActorId.PLAYER] ?: 0L, first)
    }
}

/** The duel with the [luck] there is, the square beside the hero answering [first]. */
internal fun theDuelAnswering(luck: Long, first: Option.Id): Combat {
    val duel = theDuel(luck)
    val board = Combat.Board(2, 1, null, emptySet(), emptyList(), emptySet(), listOf(Combat.Board.Spot(Combat.Square(1, 0), listOf(first), "Step in", null, emptyList())))
    return Combat(duel.title, duel.fighters, board)
}
