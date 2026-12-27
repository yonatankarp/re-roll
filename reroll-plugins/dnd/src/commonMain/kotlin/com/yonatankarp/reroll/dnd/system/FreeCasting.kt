package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor

// Spells cast without a slot, as Favored Enemy lets a ranger cast Hunter's Mark, each cast spending one of its uses.

/** The pool a feature of [this] creature counts its casts of [spell] without a slot in; null when none lets it. */
internal fun Actor.freeCastPool(spell: Spell.Id): Pool? =
    build?.passives.orEmpty().filterIsInstance<Passive.FreeCasts>().firstOrNull { spell in it.spells }?.pool

// shortcut: a spell that spends a second slot is never cast without a slot, though the second is still spent so; offer
// one once a feature casts such a spell freely.

/**
 * Whether [this] creature can cast [spell] without a slot now, on its turn: a feature lets it and has a use left, the
 * part of its turn the spell's casting time spends is left, and nothing bars it from spells. A slot spent this turn
 * does not stop it, as it spends none. A spell that spends a second slot besides its own ([Spell.alsoSpends]) is never
 * cast so, as a free cast spends no slot.
 */
internal fun Actor.canCastFreeNow(spell: Spell, rulebook: Rulebook): Boolean {
    val pool = freeCastPool(spell.id) ?: return false
    val turnAllows = when (spell.castingTime) {
        Spell.CastingTime.Action -> budget.action && !onSurgedAction
        Spell.CastingTime.BonusAction -> budget.bonusAction
        Spell.CastingTime.Reaction -> false
    }
    return turnAllows && hasUseLeft(pool, rulebook) && !barredFromSpells && spell.alsoSpends == null
}
