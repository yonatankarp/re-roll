package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * Which of the [candidates] [attacker]'s spell attack with [action], a levelled spell's cast with a [slot] of that
 * level, leaps to from the last of those it [leapt] from, keeping the damage [type] it dealt. The candidates come in the
 * order the leap would take them by itself: the nearest first, then the fewest Hit Points, then the Initiative order.
 */
data class ChooseLeap(
    val attacker: ActorId,
    val action: KnownAction.Id,
    val slot: Spell.Level?,
    val leapt: List<ActorId>,
    val type: DamageType?,
    val candidates: List<ActorId>,
) : DndResume {
    /** Each creature by its id. */
    val offered: List<Offering<ActorId>> get() = candidates.map { Offering(it, Option(Option.Id(it.value), it.value)) }

    val options: List<Option> get() = offered.map { it.option }

    /** The attack roll at the creature answered. */
    override fun answered(answer: Option.Id): DndFrame =
        leapingTo(offered.find { it.option.id == answer }?.what ?: throw Refusal("Not a creature the orb leaps to: $answer"))

    /** The attack roll at [target], once the attack leaps there. */
    internal fun leapingTo(target: ActorId): DndFrame.AttackRoll =
        DndFrame.AttackRoll(attacker, action, target, slot = slot, leapt = leapt, type = type)
}
