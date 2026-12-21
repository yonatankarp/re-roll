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
 * [damages] as [this] creature's [action] deals them to [target]: each part whose type its creature picks (a stat
 * block's `types`, or the first part where the spell attack lets its caster pick) of the type the target takes the most
 * from (`mostTakenOf`: vulnerable, then undefended, then resisted, then immune or absorbed, the first
 * written of equals); the others as they are. Picking draws no dice.
 */
internal fun Actor.typedAgainst(action: KnownAction.Id, target: Actor, damages: List<Damage>, rulebook: Rulebook): List<Damage> {
    val spellTypes = spellAttackOf(action)?.types.orEmpty()
    if (spellTypes.isEmpty() && damages.all { it.types.isEmpty() }) return damages
    val response = target.damageResponse(rulebook)
    return damages.mapIndexed { index, damage ->
        val type = response.mostTakenOf(if (index == 0 && spellTypes.isNotEmpty()) spellTypes else damage.types)
        if (type == null) damage else Damage(damage.amount, type)
    }
}
