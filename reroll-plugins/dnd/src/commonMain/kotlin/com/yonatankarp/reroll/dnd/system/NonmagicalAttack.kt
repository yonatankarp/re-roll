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

/**
 * Whether [this] creature's [action] is a nonmagical attack ([isNonmagicalAttack]), or one with a magic weapon that needs
 * attunement it has not made, that no passive of its makes magical.
 */
internal fun Actor.attacksNonmagically(action: KnownAction.Id, rulebook: Rulebook): Boolean {
    val unattuned = weaponOf(action)?.let { unattunedTo(it, rulebook) } == true
    if (!unattuned && !action.isNonmagicalAttack(rulebook)) return false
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

// A bow is the ammunition weapon held in two hands that is not Loading: a crossbow and a musket are Loading, and a sling
// and a blowgun are held in one hand. No weapon names its ammunition, so this is how its arrows are told.
private fun Weapon.isBow() = Weapon.Property.TwoHanded in properties && Weapon.Property.Loading !in properties
