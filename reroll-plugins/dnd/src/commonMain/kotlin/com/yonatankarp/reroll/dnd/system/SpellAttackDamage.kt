package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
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
 * [damages] as [this] creature's [action] deals them to [target]: the first part, where the spell attack lets its
 * caster pick its type, of the type [picked] as it was cast; with none picked, and each part a stat block prints with
 * `types`, of the type the target takes the most from as that attack (`mostTakenOf`: vulnerable, then undefended, then resisted, then
 * immune or absorbed, the first written of equals); the others as they are. Picking draws no dice.
 */
internal fun Actor.typedAgainst(
    action: KnownAction.Id,
    target: Actor,
    damages: List<Damage>,
    rulebook: Rulebook,
    picked: DamageType? = null,
): List<Damage> {
    val spellTypes = spellAttackOf(action)?.types.orEmpty()
    if (spellTypes.isEmpty() && damages.all { it.types.isEmpty() }) return damages
    val response = target.damageResponse(rulebook)
    return damages.mapIndexed { index, damage ->
        val type = if (index == 0 && spellTypes.isNotEmpty()) picked ?: response.mostTakenOf(spellTypes) else response.mostTakenOf(damage.types, attacksNonmagically(action, rulebook))
        if (type == null) damage else Damage(damage.amount, type)
    }
}

/**
 * The damage type [this] creature's spell attack [action] deals [target] where its caster picks one: the type the target
 * takes the most from, as [typedAgainst] picks it; null for an attack whose caster picks none.
 */
internal fun Actor.typeAgainst(action: KnownAction.Id, target: Actor, rulebook: Rulebook): DamageType? =
    spellAttackOf(action)?.types?.takeIf { it.isNotEmpty() }?.let { target.damageResponse(rulebook).mostTakenOf(it) }
