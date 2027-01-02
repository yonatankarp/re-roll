package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

// A shape-changer's shapes: the one it is in, the shift into another, and what a shift gains it.

/** The shape of its own stat block [this] monster is in, where it is in another than the first it prints. */
internal val Actor.shape: Modifier.Shape? get() = effects.firstNotNullOfOrNull { it.modifier as? Modifier.Shape }

/**
 * What [this] monster's Shape-Shift printed at [place] into its shape named [shape] leaves: the shape it was in ended,
 * and the new one taken until it is ended, from that action; none taken for its first shape, which it is in with none.
 */
internal fun Actor.shifted(place: Int, shape: String, rulebook: Rulebook): List<DndEvent> {
    val ended = effects.filter { it.modifier is Modifier.Shape }.map { DndEvent.EffectEnded(id, it.source, it.caster) }
    val taken = ActiveEffect(ActiveEffect.Source.ofPrinted(place), id, ActiveEffect.What.Changes(Modifier.Shape(shape)), ActiveEffect.Lasts.UntilEnded)
    return ended + listOfNotNull(DndEvent.EffectAdded(id, taken).takeIf { shape != ownStatBlock(rulebook).shapes.firstOrNull()?.name })
}

/**
 * How much more damage a round [actor] is likely to deal in its shape named [shape], printed at [place], than in the one
 * it is in ([threat]): below 0 where it would deal less.
 */
internal fun DndState.shapeGain(actor: Actor, place: Int, shape: String, rulebook: Rulebook): Double {
    val after = actor.shifted(place, shape, rulebook).fold(this) { state, event -> state.apply(event) }
    return after.threat(after.actors.getValue(actor.id), rulebook) - threat(actor, rulebook)
}
