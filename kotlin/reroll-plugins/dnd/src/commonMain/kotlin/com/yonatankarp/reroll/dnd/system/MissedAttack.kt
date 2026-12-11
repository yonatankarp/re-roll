package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * A missed attack, and whether [attacker] spends its Heroic Inspiration to roll again its attack with [action] at
 * [target] that missed, a levelled spell's with the [slot] it was cast with.
 */
data class MissedAttack(
    val attacker: ActorId,
    val action: KnownAction.Id,
    val target: ActorId,
    val withoutModifier: Boolean = false,
    val slot: Spell.Level? = null,
) : DndResume {
    val options: List<Option> get() = listOf(REROLL, KEEP)

    override fun answered(answer: Option.Id): DndFrame = when (answer) {
        REROLL.id -> DndFrame.Reroll(attacker, action, target, withoutModifier, slot)
        KEEP.id -> DndFrame.KeepTheMiss(attacker, target)
        else -> throw Refusal("Not an answer to a reroll: $answer")
    }

    private companion object {
        val REROLL = Option(Option.Id("reroll"), "Reroll with Heroic Inspiration")
        val KEEP = Option(Option.Id("decline"), "Keep the miss")
    }
}
