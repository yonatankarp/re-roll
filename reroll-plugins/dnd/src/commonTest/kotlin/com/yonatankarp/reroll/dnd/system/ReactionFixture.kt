package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// The Reactions the player is asked about, and answering them.

/** Casting Shield with a slot of [slot], as offered. */
fun castingShield(slot: Int = 1) = Reaction.Cast(SHIELD.id, Spell.Level.of(slot))

/** Shield's option, labelled by its id. */
fun shieldOption(slot: Int = 1) = Option(Option.Id("cast:${SHIELD.id}"), "Cast ${SHIELD.id} (level $slot slot)")

/** [hero] as another creature, [id], of the party unless [side] says: its build, gear and Hit Points, with nothing spent. */
fun asACompanion(hero: Actor, id: ActorId = ALLY, side: Actor.Side = Actor.Side.Party): Actor = Actor(
    id, side, hero.hp, 0, hero.deathSaves, emptyList(), hero.exhaustion, Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, hero.inventory, hero.build, heroicInspiration = false, monster = null,
    pregen = hero.pregen,
)

/** Letting a hit land, as offered. */
val TAKE_THE_HIT = Option(Option.Id("decline"), "Take the hit")

/** The Reaction offer a step asks, if any. */
fun SystemResult<DndEvent, DndFrame, DndResume>.offer(): Decision<DndFrame, DndResume>? =
    next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision?.takeIf { it.resume is ReactionOffer }

/**
 * [attacker]'s attack roll with [action] at [target] on dice showing [faces], with the Reaction it offers taken by the
 * first option, if it offers one: the roll's events, then those of the Reaction.
 */
fun attackedTakingTheReaction(
    state: DndState,
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    vararg faces: Int,
    rules: DndSystem = ARENA_RULES,
): List<Occurrence<DndEvent>> {
    val rolled = rules.runFrame(DndFrame.AttackRoll(attacker, action, target), state, ScriptedDice(faces.toList()))
    val offer = rolled.offer() ?: return rolled.events
    return rolled.events + rules.runFrame(offer.answered(offer.options.first().id), state.after(rolled.events), noDice()).events
}

/** A Reaction offered taken by its first option, and nothing else answered. */
val TAKING_THE_REACTION: (Decision<DndFrame, DndResume>, DndState) -> Option.Id? = { asked, _ ->
    if (asked.resume is ReactionOffer) asked.options.first().id else null
}
