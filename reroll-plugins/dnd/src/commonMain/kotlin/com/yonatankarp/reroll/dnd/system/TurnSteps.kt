package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// A turn in a fight: what it offers, whether it goes on after an action, the look at the fight after each step, and
// its end.

/**
 * What [this] creature, up, can choose on its turn in [combat] besides ending it, in the order offered: its attacks
 * and the saves its stat block forces and its sure actions, potions and features, its attacks on the map's objects, what a feature left to extend, its spells, the weapons it can pick up, the doors beside it, moving while it has
 * somewhere to go, standing up and the tactics, and running from a fight the story lets the party run from (the
 * player alone). An Incapacitated or halted creature can choose none of it.
 */
internal fun Actor.turnChoices(state: DndState, combat: Combat, rulebook: Rulebook): List<TurnChoice> {
    if (isIncapacitated || isHalted) return emptyList()
    val moving = if (squaresToMove(state, rulebook).isEmpty()) emptyList() else listOf(TurnChoice.Move(feetLeft(state, rulebook)))
    val fleeing = if (id == ActorId.PLAYER && combat.options.canFlee) {
        listOf(TurnChoice.Flee(state.provokedByFleeing(this, rulebook).size))
    } else {
        emptyList()
    }
    val attacks = attacks(state, rulebook)
    return withDrinks(attacks.filterNot { it.action.isSpell } + saveActions(state, rulebook) + sureActions(state, rulebook), state, rulebook) + smashes(state, rulebook) +
        extensions() +
        spellChoices(attacks, state, rulebook) + pickingUp(state) + doors(state) + moving + tactics(state, rulebook) + fleeing
}

/**
 * Whether [this] creature's turn goes on after what it did: while it is up and its turn offers something besides
 * ending it ([turnChoices]). Running from the fight is on offer all fight long, whatever the turn has left, so it
 * holds no turn open.
 */
private fun Actor.keepsActing(state: DndState, combat: Combat, rulebook: Rulebook): Boolean =
    !isDown && turnChoices(state, combat, rulebook).any { it !is TurnChoice.Flee }

/** An action that ended the fight leaves nothing to do after it, and the monsters gone with the fight. */
internal fun afterAction(frame: DndFrame.AfterAction, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val combat = state.combat
    return if (combat == null || state.actors.getValue(frame.actor).keepsActing(state, combat, rulebook)) SystemResult() else endTurn(state, rulebook, dice)
}

/**
 * Grapples that no longer hold end first, as the fight is looked at, then what a creature can no longer keep up, then,
 * while the fight goes on, the Reaction of each monster that gives up.
 */
internal fun combatEndChecked(state: DndState, rulebook: Rulebook): Stepped {
    val over = fightOver(state, rulebook)
    val ended = state.releasedGrapples(rulebook) + state.droppedUnkept(rulebook)
    val givenUp = if (over.events.isEmpty()) state.reactionsGivenUp(rulebook) else emptyList()
    return SystemResult(events = (ended + givenUp).map { Occurrence.Own(it) } + over.events, next = over.next)
}

/**
 * The turn of whoever's turn it is ends: the monsters that give up go first ([givingUpAsTheTurnEnds]), then, underwater,
 * its suffocating once it is out of breath, with a look at the fight after it, then what the effects on it deal it,
 * one source at a time with a look at the fight after each, then the rest of the turn's end.
 */
internal fun endTurn(state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val combat = state.combat ?: return SystemResult()
    state.givingUpAsTheTurnEnds(combat, rulebook)?.let { return it }
    val ending = state.actors.getValue(combat.current)
    val suffocated = state.suffocating(ending, rulebook)
    val looked = if (suffocated.isEmpty()) emptyList() else listOf(Next.Run(DndFrame.CheckCombatEnd))
    val ticks = ending.turnEndDamage()
    if (suffocated.isEmpty() && ticks.isEmpty()) return finishTurn(state, rulebook, dice)
    return SystemResult(suffocated, looked + ticks.map { Next.Run(it) } + Next.Run(DndFrame.FinishTurn))
}

/** What one source of [frame]'s damage deals as the turn ends, then a look at the fight when it dealt any. */
internal fun turnEndDamageDealt(frame: DndFrame.TurnEndDamage, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val dealt = state.turnEndDamaged(frame, rulebook, dice)
    return if (dealt.isEmpty()) SystemResult() else SystemResult(events = dealt, next = listOf(Next.Run(DndFrame.CheckCombatEnd)))
}

/**
 * The rest of a turn's end: the saves its creature makes again, the halts and the other effects that end with it, then
 * the turn passes on ([passing]). Where a monster besides that creature prints Legendary Actions that play, what lasts
 * until the end of that creature's turn ends too, as the turn is over, with what it decided for a first attack roll it
 * never made ([lapseAsItsTurnEnds]), and the turn passes only after the moment its
 * Legendary Actions are taken in ([DndFrame.LegendaryMoment], then [DndFrame.PassTurn]); otherwise it passes at once.
 */
internal fun finishTurn(state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val combat = state.combat ?: return SystemResult()
    val ending = state.actors.getValue(combat.current)
    val saved = (state.savedAgain(ending, rulebook, dice) + state.haltsEnding() + state.endingWithTheTurn())
        .map { Occurrence.Own(it) }
    val before = saved.fold(state) { folded, it -> folded.apply(it.event) }
    if (!state.holdsALegendaryBesidesTheCurrent(combat, rulebook)) return before.passing(saved, rulebook, dice)
    val ended = (before.endingAsItsCastersTurnEnds() + listOfNotNull(ending.lapseAsItsTurnEnds())).map { Occurrence.Own(it) }
    return SystemResult(
        events = saved + ended,
        next = listOf(Next.Run(DndFrame.LegendaryMoment(ending.id)), Next.Run(DndFrame.PassTurn)),
    )
}

/** The turn of whoever's turn it is, ended, passes on ([passing]). */
internal fun passTurn(state: DndState, rulebook: Rulebook, dice: Dice): Stepped =
    if (state.combat == null) SystemResult() else state.passing(emptyList(), rulebook, dice)

/**
 * The turn of whoever's turn it is passes on, after the [ended] events of its end: what runs out as it passes ends
 * ([runningOutAsTheTurnPasses]) and what ran out on a turn passed over ends, and last, as the next creature's turn
 * starts, its Regeneration ([regenerated]) unless damage stopped it before the turn came to it, what its features give
 * it then ([turnStartFeatures]), the recharges of its actions ([recharged]) and its Legendary Actions given back
 * ([legendaryRestored]), then the save Reactions its start sets off ([turnStartReactions]); a fight
 * with nothing done for long enough, and no monster still to arrive, ends in a stand-off instead, which ends everything
 * and starts no turn.
 */
private fun DndState.passing(ended: List<Occurrence<DndEvent>>, rulebook: Rulebook, dice: Dice): Stepped {
    val combat = checkNotNull(combat)
    val passed = Occurrence.Own(DndEvent.TurnAdvanced)
    // Those kept for an Initiative count come in as the turn passes over it, so theirs is the turn it passes to.
    val counted = arrivingAtTheCount(rulebook).map { Occurrence.Own(it) }
    val early = counted.fold(this) { folded, it -> folded.apply(it.event) }
    val turned = early.apply(passed.event)
    // A fight with monsters still to arrive in a round, those coming in as this turn passes among them, goes on
    // however calm.
    val calm = turned.combat?.let { it.calmRounds >= STAND_OFF_ROUNDS && !combat.plan.roundArrivals } ?: false
    if (calm) {
        return SystemResult(ended + passed + standOff(turned, rulebook))
    }
    val arrived = turned.arrivingAsTheRoundBegins(combat.round, rulebook).map { Occurrence.Own(it) }
    val joined = arrived.fold(turned) { folded, it -> folded.apply(it.event) }
    val ranOut = runningOutAsTheTurnPasses(checkNotNull(joined.combat)).map { Occurrence.Own(it) }
    val after = ranOut.fold(joined) { folded, it -> folded.apply(it.event) }
    val starting = after.actors.getValue(checkNotNull(after.combat).current)
    // The marks it bore until the turn passed to it, which the turn's passing has cleared.
    val bore = actors[starting.id]?.usedThisTurn.orEmpty()
    val started = (
        after.passedOverRunOuts() + starting.regenerated(rulebook, bore) + starting.turnStartFeatures(rulebook) +
            starting.recharged(rulebook, dice) + starting.legendaryRestored(rulebook)
        )
        .map { Occurrence.Own(it) }
    val reacted = after.afterOwn(started).turnStartReactions(starting.id, rulebook, dice)
    return SystemResult(ended + counted + passed + arrived + ranOut + started + reacted.events, reacted.next)
}
