package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor

/**
 * The name of the stat block action whose uses [resource] counts for [this] creature: its form's, in the pool a form's
 * uses are kept in ([poolOf]), or its own stat block's, in the pool's own name, as "Rock" for both the ape's rock and
 * its ape form's, and its Legendary Resistance's as "Legendary Resistance" where the stat block it plays prints one;
 * null for any other resource, and for a character's own.
 */
fun Actor.actionSpending(resource: Actor.Resource, rulebook: Rulebook): String? {
    if (resource == LEGENDARY_RESISTANCE && playedStatBlock(rulebook)?.legendaryResistance != null) return LEGENDARY_RESISTANCE_NAME
    val inForm = form?.let { statBlock(rulebook).actionSpending { pool -> poolOf(pool.name) == resource } }
    return inForm ?: monster?.let { ownStatBlock(rulebook).actionSpending { pool -> Actor.Resource.of(pool.name) == resource } }
}

private const val LEGENDARY_RESISTANCE_NAME = "Legendary Resistance"
