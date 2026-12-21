package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * What the policy does in a Short Rest: spends a Hit Die while it may, then changes gear when some change makes the
 * character better, and otherwise finishes resting.
 */
internal fun shortRestPolicy(choice: ShortRestChoice, state: DndState, rulebook: Rulebook): Option.Id {
    val player = state.actors.getValue(ActorId.PLAYER)
    return when {
        choice.die != null -> ShortRestChoice.SPEND
        choice.gear && player.changes(rulebook, found = null).any { player.isBetterFor(it, rulebook) } ->
            ShortRestChoice.CHANGE_GEAR.id
        else -> ShortRestChoice.FINISH.id
    }
}
