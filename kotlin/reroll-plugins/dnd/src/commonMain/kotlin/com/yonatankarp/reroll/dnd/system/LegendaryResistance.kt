package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId

/** The pool a monster counts its uses of Legendary Resistance in. */
val LEGENDARY_RESISTANCE: Actor.Resource = Actor.Resource.of("legendary-resistance")

/**
 * How many uses of Legendary Resistance [this] creature has left in [combat]: of those its stat block prints, in its
 * lair where [combat] is fought there, the ones it has not spent; null for a character, or a monster
 * whose stat block prints none. Uses spent outside the lair count against the higher count in it.
 */
fun Actor.legendaryResistanceLeft(rulebook: Rulebook, combat: Combat?): Int? {
    if (build != null) return null
    val resistance = statBlock(rulebook).legendaryResistance ?: return null
    return (resistance.most(combat.inLairOf(id)) - spent[LEGENDARY_RESISTANCE]).coerceAtLeast(0)
}

/** Whether [this] fight is fought in the lair of [actor]; false out of a fight. */
fun Combat?.inLairOf(actor: ActorId): Boolean = this?.lair == actor

/**
 * The use of Legendary Resistance [this] creature spends to succeed on a save it failed: one, where it has a use left
 * and what the failure puts at [stakes] is worth it; null otherwise. Something lasting always is; a failure that
 * changes nothing a success would not never is; damage alone is only where the failure's would drop it to 0 Hit Points
 * and the success's would not, each after its defences.
 *
 * The uses spent stay spent as the encounter keeps its monsters (#385): through a retreat and the fight met again,
 * until a Long Rest fields the survivors fresh, as an X/Day use comes back.
 */
internal fun Actor.resisting(stakes: Stakes, rulebook: Rulebook, combat: Combat?): DndEvent.ResourceSpent? {
    val left = legendaryResistanceLeft(rulebook, combat) ?: return null
    val worth = when (stakes) {
        Stakes.Lasting -> true
        Stakes.Harmless -> false
        is Stakes.Damage -> drops(stakes.failure, rulebook) && !drops(stakes.success, rulebook)
    }
    return DndEvent.ResourceSpent(id, LEGENDARY_RESISTANCE, 1).takeIf { worth && left > 0 }
}

// Whether [hits] drop [this] creature to 0 Hit Points, through its Temporary Hit Points, after its defences.
private fun Actor.drops(hits: Map<DamageType, Int>, rulebook: Rulebook): Boolean {
    val response = damageResponse(rulebook)
    val lost = hits.entries.sumOf { (type, amount) ->
        when (val taken = response.taken(amount, type)) {
            is DamageTaken.Hurt -> taken.amount
            is DamageTaken.Healed -> 0
        }
    }
    return lost >= hp + tempHp
}
