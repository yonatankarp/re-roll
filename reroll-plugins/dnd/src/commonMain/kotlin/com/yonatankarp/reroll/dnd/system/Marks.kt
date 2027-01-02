package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier

// The marks on a creature, as Hunter's Mark leaves: dice its marker's hits on it deal more; and the favors on one, as
// Divine Favor gives: dice its own hits with weapons deal more.

/**
 * The marks [marker] has left on [this] creature, one a source, in the order they were left, each dealing the dice the
 * marker's features give its spell in place of the spell's own.
 */
internal fun Actor.marksBy(marker: Actor): List<Modifier.Marked> =
    effects.filter { it.caster == marker.id }.mapNotNull { effect -> (effect.modifier as? Modifier.Marked)?.let { effect.source to it } }
        .distinctBy { (source, _) -> source }
        .map { (source, mark) -> marker.markDiceOf(source)?.let { mark.copy(dice = it) } ?: mark }

// The dice [this] creature's features give the mark of the spell [source] names, cast with a slot or without one.
private fun Actor.markDiceOf(source: ActiveEffect.Source): DiceExpression? =
    build?.passives.orEmpty().filterIsInstance<Passive.MarkDice>()
        .firstOrNull { source == ActiveEffect.Source.ofSpell(it.spell) || source == ActiveEffect.Source.ofSpell(it.spell, free = true) }?.dice

/**
 * The favors on [this] creature, one a source, in the order given, that its hit with [action] carries: an attack with a
 * weapon, wielded or thrown; none for its Unarmed Strike, a spell or a stat block's attack.
 */
internal fun Actor.favorsOn(action: KnownAction.Id): List<Modifier.Favored> {
    val weapon = when (action) {
        is KnownAction.Id.Wielded, is KnownAction.Id.Thrown -> true
        KnownAction.Id.UnarmedStrike, is KnownAction.Id.Printed, is KnownAction.Id.Cast -> false
    }
    if (!weapon) return emptyList()
    return effects.mapNotNull { effect -> (effect.modifier as? Modifier.Favored)?.let { effect.source to it } }
        .distinctBy { (source, _) -> source }.map { (_, favor) -> favor }
}

/** What these dice come to on average, as a mark adds them to a hit before the bearer's defences. */
internal val DiceExpression.average: Double get() = count * (die.sides + 1) / 2.0
