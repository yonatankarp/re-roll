package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor

// The extra dice of a hit on a creature already wounded, once a turn, as Colossus Slayer's.

// shortcut: the mark of the dice dealt goes as the attacker's own turn starts, not as each turn does, so a ranger that
// dealt them on its turn deals none on another creature's turn until then, weaker than printed. Upgrade with Sneak
// Attack's, when a turn mark can be cleared as every turn starts.
/**
 * The dice [attacker]'s hit with [action] deals more on [target] as it stands before the hit: none once dealt since the
 * attacker's turn began, none but with a weapon, wielded or thrown, and none at a creature missing no Hit Points.
 */
internal fun woundedFoeDamage(attacker: Actor, action: KnownAction.Id, target: Actor, rulebook: Rulebook): DiceExpression? {
    val extra = attacker.build?.passives.orEmpty().filterIsInstance<Passive.WoundedFoeDamage>().firstOrNull() ?: return null
    val armed = when (action) {
        is KnownAction.Id.Wielded, is KnownAction.Id.Thrown -> true
        KnownAction.Id.UnarmedStrike, is KnownAction.Id.Printed, is KnownAction.Id.Cast -> false
    }
    val wounded = target.hp < target.maxHp(rulebook)
    return extra.dice.takeIf { armed && wounded && WOUNDED_FOE !in attacker.usedThisTurn }
}

/** The mark of the extra dice dealt to a wounded creature, once a turn. */
internal val WOUNDED_FOE = Actor.TurnMark.of("wounded-foe")
