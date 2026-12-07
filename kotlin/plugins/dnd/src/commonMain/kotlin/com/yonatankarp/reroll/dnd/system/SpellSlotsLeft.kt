package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor

// Which spell slots a caster has left to cast a levelled spell with.

/** Whether [this] creature has what [action] spends besides its action: a slot for a levelled spell. */
internal fun Actor.canAfford(action: KnownAction): Boolean = when (action.cost) {
    KnownAction.Cost.Action -> true
    KnownAction.Cost.ActionAndSpellSlot -> spellOf(action.id)?.let(::canCast) ?: false
}

/** Whether [this] creature has what casting [spell] spends besides its action: a slot for a levelled spell. */
internal fun Actor.canCast(spell: Spell): Boolean = spell.isCantrip || slotToSpend(spell) != null

/** The spell [action] casts, when it casts one [this] creature's character knows. */
internal fun Actor.spellOf(action: KnownAction.Id): Spell? = when (action) {
    is KnownAction.Id.Cast -> build?.spells?.find { it.id == action.spell }
    is KnownAction.Id.Printed, is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike -> null
}

/** The slot casting [spell] spends unless a higher one is chosen: the lowest left of its level or higher. */
internal fun Actor.slotToSpend(spell: Spell): Spell.Level? = slotsLeft().firstOrNull { it >= spell.level }

/** The higher slots worth offering for [spell]: those left above the one it would spend, if a higher slot adds to it. */
internal fun Actor.upcastSlots(spell: Spell): List<Spell.Level> {
    val lowest = slotToSpend(spell)
    if (!spell.upcasts || lowest == null) return emptyList()
    return slotsLeft().filter { it > lowest }
}

/**
 * The slot casting [action] spends, after the action: none for anything but a levelled spell, else the [chosen] one,
 * or with none chosen the lowest left that will do.
 */
internal fun Actor.slotFor(action: KnownAction.Id, chosen: Spell.Level?): Spell.Level? {
    val spell = spellOf(action)?.takeUnless { it.level.isCantrip } ?: return null
    return chosen ?: checkNotNull(slotToSpend(spell)) { "${id.value} has no slot left for ${spell.id}" }
}

/** The slot of [level] as the resource a cast spends. */
internal fun spellSlot(level: Spell.Level): Actor.Resource = Actor.Resource.SpellSlot(level.value)

private fun Actor.slotsLeft(): List<Spell.Level> =
    build?.spellSlots?.levelsLeft { spent[spellSlot(it)] }.orEmpty()
