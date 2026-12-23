package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier

// Spells cast without a slot, as Favored Enemy lets a ranger cast Hunter's Mark, each cast spending one of its uses.

/** The pool a feature of [this] creature counts its casts of [spell] without a slot in; null when none lets it. */
internal fun Actor.freeCastPool(spell: Spell.Id): Pool? =
    build?.passives.orEmpty().filterIsInstance<Passive.FreeCasts>().firstOrNull { spell in it.spells }?.pool

/**
 * Whether [this] creature can cast [spell] without a slot now, on its turn: a feature lets it and has a use left, the
 * part of its turn the spell's casting time spends is left, and nothing bars it from spells. A slot spent this turn
 * does not stop it, as it spends none.
 */
internal fun Actor.canCastFreeNow(spell: Spell, rulebook: Rulebook): Boolean {
    val pool = freeCastPool(spell.id) ?: return false
    val turnAllows = when (spell.castingTime) {
        Spell.CastingTime.Action -> budget.action && !onSurgedAction
        Spell.CastingTime.BonusAction -> budget.bonusAction
        Spell.CastingTime.Reaction -> false
    }
    return turnAllows && hasUseLeft(pool, rulebook) && effects.none { it.modifier == Modifier.NoSpells }
}
