package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// Who a creature counts as its foe in a fight, and which of those it may attack or harm.

/** Whether a creature is a standing foe of [side]: on the other side, and still standing, known of or not. */
internal fun standingFoeOf(side: Actor.Side): (Actor) -> Boolean = { it.side != side && !it.isDown }

/** Whether a creature is a foe [side] knows of: a standing foe of it, and one [side] knows of. */
internal fun DndState.knownFoeOf(side: Actor.Side, rulebook: Rulebook): (Actor) -> Boolean {
    val standingFoe = standingFoeOf(side)
    val known = knownBy(side, rulebook)
    return { standingFoe(it) && known(it) }
}

/**
 * Whether [actor] may attack a creature or aim harm at it: a foe its side knows of, and not one that has [actor]
 * Charmed, as the Charmed can't attack their charmer or target it with damaging or magical effects.
 */
internal fun DndState.foeOf(actor: Actor, rulebook: Rulebook): (Actor) -> Boolean {
    val knownFoe = knownFoeOf(actor.side, rulebook)
    return { knownFoe(it) && !actor.charmedBy(it) }
}

/** The standing foes of [side] in the fight, known of or not, in the Initiative order. */
internal fun DndState.standingFoes(side: Actor.Side): List<Actor> = fighters().filter(standingFoeOf(side))

/** The foes [side] knows of in the fight, in the Initiative order. */
internal fun DndState.knownFoes(side: Actor.Side, rulebook: Rulebook): List<Actor> = fighters().filter(knownFoeOf(side, rulebook))

/** The foes in the fight [actor] may attack or harm, in the Initiative order. */
internal fun DndState.foesOf(actor: Actor, rulebook: Rulebook): List<Actor> = fighters().filter(foeOf(actor, rulebook))

/** Whether [charmer] has [this] creature Charmed. */
internal fun Actor.charmedBy(charmer: Actor): Boolean =
    effects.any { it.what == ActiveEffect.What.Has(Condition.Charmed) && it.caster == charmer.id }

/** The creatures in the fight, in the Initiative order. */
private fun DndState.fighters(): List<Actor> = combat?.order.orEmpty().map(actors::getValue)
