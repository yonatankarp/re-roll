package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Helping in a fight: distracting a foe for the next attack against it, helping an ally with its next check, and making
// a dying ally Stable.

/** What Help's effects come from. */
internal val HELP_SOURCE: ActiveEffect.Source = ActiveEffect.Source.ofTactic("help")

/**
 * The dying allies [this] creature can make Stable: each other party member in the order, within 5 feet, at 0 Hit
 * Points and neither dead nor Stable.
 */
internal fun Actor.dyingBeside(state: DndState): List<TurnChoice> = alliesOf(state)
    .filter { it.side == Actor.Side.Party && it.isDown && !it.isDead && !it.isStable }
    .filter { state.feetBetween(this, it) <= BESIDE }
    .map { TurnChoice.Stabilise(it.id) }

/**
 * Whom [this] creature can help: with an ally still standing, each foe still standing within 5 feet that its side knows
 * of, for the next attack an ally makes against it.
 */
internal fun Actor.helping(state: DndState, rulebook: Rulebook): List<TurnChoice> {
    // shortcut: Help on a check not offered until it names a skill (#308 R9c): as printed it gives Advantage only on
    // the skill or tool the helper chose; offer it again once TurnChoice.HelpCheck carries that skill (A1, D12).
    if (alliesOf(state).none { !it.isDown }) return emptyList()
    return state.knownFoes(side, rulebook).filter { state.feetBetween(this, it) <= BESIDE }.map { TurnChoice.HelpAttack(it.id) }
}

/** [helper]'s help leaves [modifier] on [helped] until the helper's next turn. */
internal fun helped(helper: ActorId, helped: ActorId, modifier: Modifier) = Occurrence.Own(
    DndEvent.EffectAdded(
        helped,
        ActiveEffect(HELP_SOURCE, helper, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilCastersNextTurn),
    ),
)

/** [helper]'s Wisdom (Medicine) check against DC 10 to make [dying] Stable. */
internal fun DndState.stabilised(
    helper: Actor,
    dying: ActorId,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val rolled = checkedInAFight(helper, DndCheck.OfSkill(Skill.Medicine, STABILISE_DC), rulebook, dice)
    return if (rolled.success) rolled.events + Occurrence.Own(DndEvent.Stabilized(dying)) else rolled.events
}

/**
 * The effects opening [this] creature to the next attack roll [attacker] makes at it: each one but Help [attacker] gave
 * itself, since Help gives Advantage only to the helper's allies, and the Vex [attacker] left on it, since Vex gives
 * Advantage only to the one who vexed it.
 */
internal fun Actor.openingsFor(attacker: ActorId): List<ActiveEffect> = effects.filter {
    when (it.what) {
        ActiveEffect.What.Changes(Modifier.OpenToTheNextAttack) -> !(it.source == HELP_SOURCE && it.caster == attacker)
        ActiveEffect.What.Changes(Modifier.Vexed) -> it.caster == attacker
        else -> false
    }
}

/**
 * What the next attack roll [attacker] makes at [this] creature spends: each effect opening it to that attack, by its
 * caster, so Help [attacker] gave itself stays for the next ally.
 */
internal fun Actor.openingsSpent(attacker: ActorId): List<DndEvent> =
    openingsFor(attacker).map { DndEvent.EffectEnded(id, it.source, it.caster) }

/** [this] creature's allies in the fight, in the order, other than itself. */
internal fun Actor.alliesOf(state: DndState): List<Actor> =
    state.combat?.order.orEmpty().map(state.actors::getValue).filter { it.side == side && it.id != id }

private const val BESIDE = 5

internal val STABILISE_DC = Dc.of(10)
