package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId

// A spell's costly Material components: had, to cast it, and paid for when the spell consumes them.

/**
 * Whether [caster] has what [spell]'s costly Material components are worth, when it has any: a member of the party
 * casts it only while it has at hand one of the items that is the component, worth as much ([componentCarried]), or the
 * party's gold covers them all, as no Component Pouch or focus stands in for one with a cost. Any other creature's
 * spells need no Material components.
 */
// shortcut: without such an item, a costly component is had when the party's gold covers its worth, and each caster
// weighs its own against the same gold; upgrade when buying components plays.
internal fun DndState.hasMaterialFor(caster: Actor, spell: Spell, rulebook: Rulebook): Boolean {
    val material = spell.material ?: return true
    return caster.side != Actor.Side.Party || caster.componentCarried(material, rulebook) != null || gold >= material.worth
}

/** Whether [caster] has the costly components of the spell [action] casts, if it casts one ([hasMaterialFor]). */
internal fun DndState.hasMaterialFor(caster: Actor, action: KnownAction, rulebook: Rulebook): Boolean =
    caster.spellOf(action.id)?.let { hasMaterialFor(caster, it, rulebook) } ?: true

/** The first item this creature has at hand ([atHand]) that is one of [material]'s items, priced at its worth or more; null for none. */
internal fun Actor.componentCarried(material: Spell.Material, rulebook: Rulebook): ContentId? =
    atHand().firstOrNull { it in material.items && (rulebook.item(it)?.cost ?: Coins.None) >= material.worth }

/**
 * What [caster]'s party spends as [spell] consumes its costly components: the item at hand that is the component,
 * used up, or else the gold; nothing when it consumes none.
 */
internal fun Actor.materialSpent(spell: Spell, rulebook: Rulebook): List<DndEvent> {
    val material = spell.material ?: return emptyList()
    if (side != Actor.Side.Party || material.consumes == Coins.None) return emptyList()
    val item = componentCarried(material, rulebook)
    return listOf(if (item != null) DndEvent.ItemUsed(id, item) else DndEvent.GoldSpent(material.consumes))
}
