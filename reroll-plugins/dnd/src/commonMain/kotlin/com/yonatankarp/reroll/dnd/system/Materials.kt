package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId

// A spell's Material components: those with no cost fetched from a Component Pouch or a Spellcasting Focus, and costly
// ones had, to cast it, and paid for when the spell consumes them.

/**
 * Whether [caster] has what [spell]'s costly Material components are worth, when it has any: a member of the party
 * casts it only while it has at hand one of the items that is the component, worth as much ([componentCarried]), or the
 * party's gold covers them all, as no Component Pouch or focus stands in for one with a cost; and for a spell with no
 * costly components, whether it has what its other Material components ask ([hasFreeMaterialFor]). Any other
 * creature's spells need no Material components.
 */
// shortcut: without such an item, a costly component is had when the party's gold covers its worth, and each caster
// weighs its own against the same gold; upgrade when buying components plays.
internal fun DndState.hasMaterialFor(caster: Actor, spell: Spell, rulebook: Rulebook): Boolean {
    val material = spell.material ?: return caster.hasFreeMaterialFor(spell, rulebook)
    return caster.side != Actor.Side.Party || caster.componentCarried(material, rulebook) != null || gold >= material.worth
}

/**
 * Whether [this] creature has what a Component Pouch or a Spellcasting Focus gives of [spell]'s Material components,
 * when it has one (one with a cost [hasMaterialFor] weighs in its place): a character casts it only with a pouch at
 * hand, or a Spellcasting Focus at hand of the kind one of its classes casts with that has the spell among its own
 * ([CharacterBuild.spellsOf]), on its spell list or off it. A spell its species or lineage gives is fetched from a pouch
 * alone. A creature that is no character, a monster casting as its stat block does, needs none.
 */
// shortcut: a spell its species or lineage gives that it learned in a class too is cast as the species' alone, with that
// ability, so no focus of the class serves for it (weaker); upgrade when a character picks which of the two it casts.
internal fun Actor.hasFreeMaterialFor(spell: Spell, rulebook: Rulebook): Boolean {
    val build = build
    if (build == null || !spell.materialComponent) return true
    val focuses = build.classes.filter { spell.id in build.spellsOf(it.id) }.mapNotNull { it.focus }
        .takeIf { spell.id !in build.originSpells }.orEmpty()
    return atHand().mapNotNull(rulebook::item).any { item -> item.componentPouch || item.focus in focuses }
}

/** Whether [caster] has the Material components of the spell [action] casts, if it casts one ([hasMaterialFor]). */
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
