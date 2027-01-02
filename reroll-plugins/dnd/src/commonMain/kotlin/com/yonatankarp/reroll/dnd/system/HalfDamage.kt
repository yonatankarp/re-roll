package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * Whether this creature's miss with [action] still deals half its damage: a spell's that says so, as Acid Arrow's, or a
 * cantrip's with Potent Cantrip.
 */
internal fun Actor.halvesItsMiss(action: KnownAction.Id): Boolean {
    val spell = spellOf(action) ?: return false
    val own = when (val resolves = spell.resolves) {
        is Spell.Resolution.Attack -> resolves.halvesOnAMiss
        is Spell.Resolution.Save, is Spell.Resolution.Automatic -> false
    }
    return own || isPotent(spell)
}

/**
 * What a successful save against this creature's [spell] leaves of its damage: half where the spell says so, as
 * Thunderwave's, or of a cantrip's with Potent Cantrip.
 */
internal fun Actor.savedDamageOf(spell: Spell): SavedDamage = if (spell.halvedOnASave || isPotent(spell)) SavedDamage.Half else SavedDamage.None

/** Whether a successful save against this spell still takes half its damage. */
private val Spell.halvedOnASave: Boolean
    get() = ((resolves as? Spell.Resolution.Save)?.onFail as? Spell.Resolution.Save.OnFail.Damages)?.halved == true

private fun Actor.isPotent(spell: Spell): Boolean = spell.isCantrip && build?.passives.orEmpty().contains(Passive.PotentCantrip)

/**
 * [attacker]'s miss with its [action] at [target], dealt: each damage rolled as a hit's would be, at the cantrip's tier
 * or the [slot] a levelled spell was cast with, of the [type] picked for it, halved and rounded down, then dealt as [dealt] does.
 */
internal fun DndState.missDealt(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    slot: Spell.Level?,
    type: DamageType?,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val missing = actors.getValue(attacker)
    val numbers = missing.numbers(rulebook)
    val damages = missing.typedAgainst(
        action, actors.getValue(target),
        slot?.let { listOf(missing.spellAttackDamage(action, it)) } ?: missing.knownActions(rulebook).single { it.id == action }.attack.damage,
        rulebook,
        type,
    )
    val byType = linkedMapOf<DamageType, Int>()
    damages.forEach { damage ->
        byType[damage.type] = (byType[damage.type] ?: 0) + damage.amount.roll(numbers, dice, 1) / 2
    }
    return dealt(target, attacker, byType, critical = false, rulebook, dice)
}
