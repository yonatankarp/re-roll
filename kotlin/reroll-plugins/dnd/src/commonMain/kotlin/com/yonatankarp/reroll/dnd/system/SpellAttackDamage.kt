package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor

/** The damage a hit of [this] creature's spell attack [action] deals cast with a slot of [slot], its level or higher. */
internal fun Actor.spellAttackDamage(action: KnownAction.Id, slot: Spell.Level): Damage {
    val spell = checkNotNull(spellOf(action)) { "$action casts no spell" }
    val attack = checkNotNull(spell.resolves as? Spell.Resolution.Attack) { "$action makes no spell attack" }
    return attack.damageWith(spell.levelsAbove(slot))
}

/** The spell attack [this] creature makes with [action], or null for an action casting no spell attack. */
internal fun Actor.spellAttackOf(action: KnownAction.Id): Spell.Resolution.Attack? = spellOf(action)?.resolves as? Spell.Resolution.Attack

/**
 * [damages] as [this] creature's [action] deals them to [target]: the first of them of the type the target takes the
 * most from, where the spell attack lets its caster pick the type; as they are otherwise.
 */
internal fun Actor.typedAgainst(action: KnownAction.Id, target: Actor, damages: List<Damage>, rulebook: Rulebook): List<Damage> {
    val types = spellAttackOf(action)?.types.orEmpty()
    val type = target.damageResponse(rulebook).mostTakenOf(types) ?: return damages
    return damages.mapIndexed { index, damage -> if (index == 0) Damage(damage.amount, type) else damage }
}
