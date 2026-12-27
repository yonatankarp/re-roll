package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * Which of the [types] [attacker]'s spell attack with [action] at [target], a levelled spell's cast with a [slot] of
 * that level, deals, picked as it is cast before the attack roll and kept wherever it leaps.
 */
data class ChooseOrbType(
    val attacker: ActorId,
    val action: KnownAction.Id,
    val target: ActorId,
    val slot: Spell.Level?,
    val types: List<DamageType>,
) : DndResume {
    /** Each type by its name. */
    val offered: List<Offering<DamageType>> get() = types.map { Offering(it, Option(Option.Id(it.name), it.name)) }

    val options: List<Option> get() = offered.map { it.option }

    /** The attack roll, of the type answered. */
    override fun answered(answer: Option.Id): DndFrame {
        val type = offered.find { it.option.id == answer }?.what ?: throw Refusal("Not a type the orb is offered in: $answer")
        return DndFrame.AttackRoll(attacker, action, target, slot = slot, type = type)
    }
}

/** The type the policy casts [choice]'s orb in: the one its target takes the most from, the first offered of equals. */
internal fun orbTypePolicy(choice: ChooseOrbType, state: DndState, rulebook: Rulebook): Option.Id =
    Option.Id((state.actors[choice.target]?.let { state.damageResponseOf(it, rulebook) }?.mostTakenOf(choice.types) ?: choice.types.first()).name)
