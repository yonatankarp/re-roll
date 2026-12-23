package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.halved
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverBetween
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// What goes off as an object on a fight's map is destroyed.

/**
 * [thing]'s burst as it is destroyed, where everyone now stands: the damage rolled once, first, then each creature it
 * catches ([caughtIn]), in the Initiative order, saving against it in turn, each where those before it were left. A
 * failure takes all of it, a success half where the burst does half and none otherwise, each dealt as a hit's damage
 * is. Nothing for an object with no burst.
 */
// shortcut: a burst damages creatures only, never the other objects it reaches, so one burst sets off no other (weaker).
internal fun DndState.burstOf(thing: MapObject, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val burst = thing.burst ?: return emptyList()
    val rolled = burst.damage.roll(dice, times = 1)
    var now = this
    return caughtIn(thing, burst).flatMap { (creature, cover) ->
        val thrown = now.actors.getValue(creature.id).rollSave(burst.save, burst.dc, now, rulebook, dice, cover)
        val taken = when {
            !thrown.saved -> rolled
            burst.half -> halved(rolled)
            else -> 0
        }
        val events = listOfNotNull(thrown.rolled).map { Occurrence.Own(it) } +
            now.dealt(creature.id, mapOf(burst.type to taken), critical = false, rulebook, dice)
        now = now.afterOwn(events)
        events
    }
}

/**
 * Each living creature with a square that [burst] from [thing] catches, in the Initiative order, with the cover it has
 * against it: from the square of the object within the burst's radius where it has the least cover, the nearest of
 * equals; none that is behind Total Cover from every one.
 */
private fun DndState.caughtIn(thing: MapObject, burst: MapObject.Burst): List<Pair<Actor, Cover>> = everyoneIn().mapNotNull { creature ->
    val at = checkNotNull(squareOf(creature)) { "${creature.id.value} stands nowhere" }
    thing.at
        .filter { it.feetTo(at) <= burst.radius }
        .map { Origin(it.feetTo(at), coverBetween(it, at, setOf(creature.id))) }
        .filter { it.cover != Cover.Total }
        .minWithOrNull(compareBy<Origin> { it.cover }.thenBy { it.feet })
        ?.let { creature to it.cover }
}

/** A square of an object a burst could reach a creature from: how far, and the cover the creature has against it. */
private class Origin(val feet: Int, val cover: Cover)
