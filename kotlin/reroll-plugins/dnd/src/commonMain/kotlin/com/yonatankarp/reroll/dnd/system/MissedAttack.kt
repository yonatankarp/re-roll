package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * A missed attack, and whether [attacker] spends its Heroic Inspiration to roll again its attack with [action] at
 * [target] that missed, a levelled spell's with the [slot] it was cast with, one that [leapt] to it from the creatures
 * it struck before, of the damage [type] picked for it, an [opportunity] attack the Opportunity Attack [target]
 * provoked from [provokedFrom]; the higher of its two d20s under Advantage or Disadvantage ([kept], null for one die) and
 * what its effects' dice [added], which a reroll keeps, as it keeps the Luck Point chosen before the roll ([luck]).
 */
data class MissedAttack(
    val attacker: ActorId,
    val action: KnownAction.Id,
    val target: ActorId,
    val withoutModifier: Boolean = false,
    val slot: Spell.Level? = null,
    val leapt: List<ActorId> = emptyList(),
    val type: DamageType? = null,
    val opportunity: Boolean = false,
    val provokedFrom: Square? = null,
    val kept: D20Face? = null,
    val added: Int = 0,
    val luck: Luck? = null,
) : DndResume {
    /** Rerolling first, then keeping the miss. */
    val offered: List<Offering<Answer>> get() = listOf(Offering(Answer.Reroll, REROLL), Offering(Answer.Keep, KEEP))

    val options: List<Option> get() = offered.map { it.option }

    override fun answered(answer: Option.Id): DndFrame =
        when (offered.find { it.option.id == answer }?.what ?: throw Refusal("Not an answer to a reroll: $answer")) {
            Answer.Reroll -> DndFrame.Reroll(attacker, action, target, withoutModifier, slot, leapt, type, opportunity, provokedFrom, kept, added, luck)
            Answer.Keep -> DndFrame.KeepTheMiss(attacker, action, target)
        }

    /** Spending Heroic Inspiration to roll again, or keeping the miss. */
    enum class Answer { Reroll, Keep }

    internal companion object {
        val REROLL = Option(Option.Id("reroll"), "Reroll with Heroic Inspiration")
        val KEEP = Option(Option.Id("decline"), "Keep the miss")
    }
}
