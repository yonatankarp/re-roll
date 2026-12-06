package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/** A missed attack, and whether [attacker] spends its Heroic Inspiration to roll again its attack with [action] at [target] that missed. */
data class MissedAttack(
    val attacker: ActorId,
    val action: KnownAction.Id,
    val target: ActorId,
    val withoutModifier: Boolean = false,
) : DndResume {
    val options: List<Option> get() = listOf(REROLL, KEEP)

    override fun answered(answer: Option.Id): DndFrame = when (answer) {
        REROLL.id -> DndFrame.Reroll(attacker, action, target, withoutModifier)
        KEEP.id -> DndFrame.KeepTheMiss(attacker, target)
        else -> throw IllegalArgumentException("Not an answer to a reroll: $answer")
    }

    private companion object {
        val REROLL = Option(Option.Id("reroll"), "Reroll with Heroic Inspiration")
        val KEEP = Option(Option.Id("decline"), "Keep the miss")
    }
}
