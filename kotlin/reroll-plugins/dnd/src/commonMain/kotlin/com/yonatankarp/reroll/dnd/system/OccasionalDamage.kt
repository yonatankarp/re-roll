package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * The damage [this] monster's hit with its printed [action] on [target] deals in place of the attack's, where its stat
 * block prints more for the moment: the target Bloodied (half its Hit Points or fewer) as the hit lands, or the attack
 * roll made with Advantage ([edge]). Null where it prints none, or the moment is not this one.
 */
internal fun Actor.occasionalDamage(action: KnownAction.Id, target: Actor, edge: Edge, rulebook: Rulebook): List<Damage>? {
    val place = (action as? KnownAction.Id.Printed)?.index ?: return null
    val occasional = monster?.let { rulebook.monster(it) }?.action(place)?.occasional ?: return null
    val now = when (occasional.on) {
        Monster.Action.Occasional.On.BloodiedTarget -> target.hp * 2 <= target.maxHp(rulebook)
        Monster.Action.Occasional.On.Advantage -> edge == Edge.Advantage
    }
    return occasional.damage.takeIf { now }
}
