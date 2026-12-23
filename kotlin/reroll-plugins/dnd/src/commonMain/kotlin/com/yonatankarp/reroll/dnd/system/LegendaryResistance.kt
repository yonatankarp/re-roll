package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent

/** The pool a monster counts its uses of Legendary Resistance in. */
val LEGENDARY_RESISTANCE: Actor.Resource = Actor.Resource.of("legendary-resistance")

/**
 * How many uses of Legendary Resistance [this] creature has left: of those its stat block prints, the ones it has not
 * spent; null for a character, or a monster whose stat block prints none.
 */
fun Actor.legendaryResistanceLeft(rulebook: Rulebook): Int? {
    if (build != null) return null
    val resistance = statBlock(rulebook).legendaryResistance ?: return null
    return (resistance.perDay - spent[LEGENDARY_RESISTANCE]).coerceAtLeast(0)
}

/**
 * The use of Legendary Resistance [this] creature spends to succeed on a save it failed: one, where it has a use left
 * and what the failure puts at [stakes] is worth it; null otherwise. Something lasting always is; a failure that
 * changes nothing a success would not never is; damage alone is only where the failure's would drop it to 0 Hit Points
 * and the success's would not, each after its defences.
 *
 * shortcut: uses last one fight; a monster re-fought after a retreat would come back with its uses (and its HP, as
 * on main), stronger than printed, so this per-fight reset waits for #385 (an encounter keeps its monsters' state
 * across a retreat), which lands first. A lair's
 * higher count is not played, so a monster in its lair resists `perDay` times, fewer than printed (#362 S4).
 */
internal fun Actor.resisting(stakes: Stakes, rulebook: Rulebook): DndEvent.ResourceSpent? {
    val left = legendaryResistanceLeft(rulebook) ?: return null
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
