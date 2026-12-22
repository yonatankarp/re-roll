package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins

// A spell's costly Material components: had, to cast it, and paid for when the spell consumes them.

/**
 * Whether [caster] has what [spell]'s costly Material components are worth, when it has any: a member of the party
 * casts it only while the party's gold covers them all, as no Component Pouch or focus stands in for one with a cost.
 * Any other creature's spells need no Material components.
 */
// shortcut: a costly component is had when the party's gold covers its worth, never carried as an item, and each caster
// weighs its own against the same gold; upgrade when the party's gear holds components.
internal fun DndState.hasMaterialFor(caster: Actor, spell: Spell): Boolean {
    val material = spell.material ?: return true
    return caster.side != Actor.Side.Party || gold >= material.worth
}

/** Whether [caster] has the costly components of the spell [action] casts, if it casts one ([hasMaterialFor]). */
internal fun DndState.hasMaterialFor(caster: Actor, action: KnownAction): Boolean =
    caster.spellOf(action.id)?.let { hasMaterialFor(caster, it) } ?: true

/** The gold [caster]'s party spends as [spell] consumes its costly components: nothing when it consumes none. */
internal fun Actor.materialSpent(spell: Spell): List<DndEvent> {
    val consumed = spell.material?.consumes ?: Coins.None
    return if (side == Actor.Side.Party && consumed > Coins.None) listOf(DndEvent.GoldSpent(consumed)) else emptyList()
}
