package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction

/**
 * Whether [action]'s attack is a nonmagical one, which a defence held only against nonmagical attacks counts against:
 * one with a weapon that is not a magic weapon, an Unarmed Strike, or a stat block's own attack; a spell's is magical.
 */
// shortcut: a stat block's attack is never magical, as none the rules play prints itself so (its spell attacks are left
// out) and no played item, feature or spell makes a weapon or an Unarmed Strike magical; upgrade when one plays.
internal fun KnownAction.Id.isNonmagicalAttack(rulebook: Rulebook): Boolean = when (this) {
    is KnownAction.Id.Wielded, is KnownAction.Id.Thrown -> weaponOf(this)?.let(rulebook::weapon)?.magical != true
    KnownAction.Id.UnarmedStrike, is KnownAction.Id.Printed -> true
    is KnownAction.Id.Cast -> false
}
