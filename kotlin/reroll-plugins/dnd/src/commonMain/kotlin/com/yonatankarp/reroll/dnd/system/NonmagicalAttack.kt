package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Passive.MagicalAttacks.Scope
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * Whether [action]'s attack is a nonmagical one, which a defence held only against nonmagical attacks counts against:
 * one with a weapon that is not a magic weapon, an Unarmed Strike, or a stat block's own attack; a spell's is magical.
 */
// shortcut: a stat block's attack is never magical, as none the rules play prints itself so (its spell attacks are left
// out); upgrade when one plays.
internal fun KnownAction.Id.isNonmagicalAttack(rulebook: Rulebook): Boolean = when (this) {
    is KnownAction.Id.Wielded, is KnownAction.Id.Thrown -> weaponOf(this)?.let(rulebook::weapon)?.magical != true
    KnownAction.Id.UnarmedStrike, is KnownAction.Id.Printed -> true
    is KnownAction.Id.Cast -> false
}

/** Whether [this] creature's [action] is a nonmagical attack ([isNonmagicalAttack]) that no passive of its makes magical. */
internal fun Actor.attacksNonmagically(action: KnownAction.Id, rulebook: Rulebook): Boolean {
    if (!action.isNonmagicalAttack(rulebook)) return false
    val scopes = build?.passives.orEmpty().filterIsInstance<Passive.MagicalAttacks>().map { it.with }.toSet()
    val firing = (action as? KnownAction.Id.Wielded)?.let { rulebook.weapon(it.weapon) }?.takeIf { Weapon.Property.Ammunition in it.properties }
    val magical = when (action) {
        is KnownAction.Id.Wielded, is KnownAction.Id.Thrown ->
            Scope.Weapons in scopes ||
                (firing != null && (Scope.Ammunition in scopes || (Scope.BowArrows in scopes && firing.isBow())))
        KnownAction.Id.UnarmedStrike -> Scope.UnarmedStrike in scopes
        is KnownAction.Id.Printed -> Scope.NaturalWeapons in scopes
        is KnownAction.Id.Cast -> true
    }
    return !magical
}

// shortcut: a bow is told from the other ammunition weapons by being Two-Handed, as no weapon names its ammunition and
// Loading is not read, so a two-handed crossbow's bolts count as a bow's arrows too (the defence plays less, weaker);
// upgrade when a weapon names its ammunition.
private fun Weapon.isBow() = Weapon.Property.TwoHanded in properties
