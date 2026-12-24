package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier

// Flat damage effects add to a creature's weapon attacks, as Rage Damage.

/**
 * What [this] creature's effects add to the first damage of its weapon attack [action]: each source's bonus once, for
 * the ability the attack is made with. A spell adds none, and so does a stat block's printed attack, which names no
 * ability.
 */
internal fun Actor.damageBonus(action: KnownAction.Id, rulebook: Rulebook): Int {
    val ability = attackAbility(action, rulebook) ?: return 0
    return effects.filter { it.modifier is Modifier.DamageBonus }.distinctBy { it.source }
        .mapNotNull { it.modifier as? Modifier.DamageBonus }
        .filter { it.ability == ability }
        .sumOf { it.bonus }
}
