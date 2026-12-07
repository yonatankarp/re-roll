package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.fog.knownBy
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
internal val HELP_SOURCE: ActiveEffect.Source = ActiveEffect.Source.of("tactic:help")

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
 * of, for the next attack against it; then each ally still standing within 5 feet, with its next check.
 */
internal fun Actor.helping(state: DndState, rulebook: Rulebook): List<TurnChoice> {
    val combat = state.combat ?: return emptyList()
    val friends = alliesOf(state).filter { !it.isDown }
    val known = state.knownBy(side, rulebook)
    val foes = combat.order.map(state.actors::getValue).filter { it.side != side && !it.isDown && known(it) }
    val atFoes = if (friends.isEmpty()) emptyList() else foes.filter { state.feetBetween(this, it) <= BESIDE }
    return atFoes.map { TurnChoice.HelpAttack(it.id) } +
        friends.filter { state.feetBetween(this, it) <= BESIDE }.map { TurnChoice.HelpCheck(it.id) }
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

/** What the next attack roll at [this] creature spends: each effect Help left opening it to that attack. */
internal fun Actor.openingsSpent(): List<DndEvent> =
    effects.filter { it.what == ActiveEffect.What.Changes(Modifier.OpenToTheNextAttack) }
        .map { DndEvent.EffectEnded(id, it.source, null) }

/** [this] creature's allies in the fight, in the order, other than itself. */
internal fun Actor.alliesOf(state: DndState): List<Actor> =
    state.combat?.order.orEmpty().map(state.actors::getValue).filter { it.side == side && it.id != id }

private const val BESIDE = 5

private val STABILISE_DC = Dc.of(10)
