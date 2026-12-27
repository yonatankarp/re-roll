package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// Weapons in a fight wholly underwater: a melee attack with one is hampered for a creature with no Swim Speed unless
// the weapon pierces, and a ranged one is hampered within its normal range and misses past it.

/**
 * Whether [action] is an attack [this] creature makes with a weapon: one it wields or throws, or a stat block's printed
 * attack that is no spell.
 */
internal fun Actor.attacksWithAWeapon(action: KnownAction.Id, rulebook: Rulebook): Boolean = when (action) {
    is KnownAction.Id.Wielded, is KnownAction.Id.Thrown -> true
    // shortcut: a stat block's printed attack counts as a weapon's, its claws and bites being its weapons, so water
    // hampers it as it does a weapon (weaker for the stat block); upgrade when stat blocks mark their weapons.
    is KnownAction.Id.Printed -> statBlock(rulebook).action(action.index)?.spell == false
    KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> false
}

/**
 * The farthest [action] reaches for [attacker] in [this] state: underwater, a ranged attack with a weapon reaches only
 * as far as its normal range, since it misses past it.
 */
internal fun DndState.reachOf(attacker: Actor, action: KnownAction, rulebook: Rulebook): Int {
    val range = action.attack.range
    val missesPastNormal = combat?.underwater == true && !range.isMelee && attacker.attacksWithAWeapon(action.id, rulebook)
    return if (missesPastNormal) range.normal ?: range.feet else range.feet
}

/**
 * Whether water hampers [attacker]'s [action] in [this] state: underwater, a ranged attack with a weapon, or a melee one
 * by a creature with no Swim Speed with a weapon whose damage is not Piercing.
 */
internal fun DndState.hamperedUnderwater(attacker: Actor, action: KnownAction, rulebook: Rulebook): Boolean {
    if (combat?.underwater != true || !attacker.attacksWithAWeapon(action.id, rulebook)) return false
    if (!action.attack.range.isMelee) return true
    return attacker.swimSpeed(rulebook) == null && action.attack.damage.first().type != DamageType.Piercing
}
