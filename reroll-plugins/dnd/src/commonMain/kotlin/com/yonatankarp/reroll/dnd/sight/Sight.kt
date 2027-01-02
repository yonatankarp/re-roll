package com.yonatankarp.reroll.dnd.sight

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// What stands between creatures in a fight, and what a creature can see of another.

/**
 * The feet between two creatures in this fight. One with no square (the map had no room for it) is taken to stand
 * with everyone, 0 feet from all.
 */
internal fun DndState.feetBetween(one: Actor, other: Actor): Int {
    val positions = combat?.placement?.positions.orEmpty()
    val from = positions[one.id] ?: return 0
    val to = positions[other.id] ?: return 0
    return from.feetTo(to)
}

/**
 * The cover [target] has against what [from] aims at it: the ground's, and half from each living creature standing
 * between them. None when either has no square.
 */
internal fun DndState.coverAgainst(from: Actor, target: Actor): Cover {
    val combat = combat ?: return Cover.None
    val positions = combat.placement.positions
    val start = positions[from.id] ?: return Cover.None
    val end = positions[target.id] ?: return Cover.None
    return coverBetween(start, end, setOf(from.id, target.id))
}

/**
 * The cover something on [to] has against what comes from [from]: the ground's, and half from each living creature
 * standing between them other than those [leaving] the count, as the two the line runs between. Lines start from
 * [point] of [from] alone when given.
 */
internal fun DndState.coverBetween(from: Square, to: Square, leaving: Set<ActorId>, point: Pair<Double, Double>? = null): Cover {
    val combat = combat ?: return Cover.None
    val positions = combat.placement.positions
    val between = actors.values.filter { it.id !in leaving && !it.isDead }.mapNotNull { positions[it.id] }.toSet()
    return combat.terrain.cover(from, to, between, point)
}

/**
 * Whether this creature is Frightened of something it can see. Out of a fight, and for a creature with no square or a
 * fear whose source is not in the run, every fear counts; in a fight, a source counts while it has a square, lives,
 * and is not behind Total Cover from the creature (a fear the creature gave itself always does).
 */
internal fun Actor.frightenedInSight(state: DndState): Boolean = effects.any { effect ->
    if (effect.what != ActiveEffect.What.Has(Condition.Frightened)) return@any false
    val source = state.actors[effect.caster]
    val positions = state.combat?.placement?.positions
    if (positions == null || source == null || positions[id] == null) return@any true
    positions[source.id] != null && !source.isDead && state.coverAgainst(this, source) != Cover.Total
}

/**
 * The light on [square]: Bright Light out of a fight, and on no square at all. In a fight, the ground's, brightened by
 * each spell's light that falls on it, Bright within its bright feet and at least Dim past them; and Darkness, whatever
 * shines there, where a spell's magical Darkness falls ([magicallyDark]).
 */
fun DndState.lightAt(square: Square?): Light {
    val terrain = combat?.terrain
    if (square == null || terrain == null) return Light.Bright
    val shed = shed
    if (shed.any { it.lit.glow is Glow.Darkness && it.fallsOn(square, terrain) }) return Light.Dark
    return shed.fold(terrain.light(square)) { light, shed ->
        when (val glow = shed.lit.glow) {
            is Glow.Shining -> when {
                !shed.fallsOn(square, terrain) -> light
                glow.bright > 0 && shed.from.feetTo(square) <= glow.bright -> Light.Bright
                light == Light.Dark -> Light.Dim
                else -> light
            }
            is Glow.Darkness -> light
        }
    }
}

/**
 * The light [senses] standing on [from] see [at] in from [feet] away, or null when they don't see it: in a spell's
 * magical Darkness only by Blindsight or Truesight, as Darkvision doesn't see through it, and from inside one the same.
 */
internal fun DndState.seenAs(senses: Senses, feet: Int, at: Square?, from: Square?): Light? {
    val light = lightAt(at)
    // shortcut: a creature standing in a spell's Darkness sees nothing out of it, however lit, but by Blindsight or
    // Truesight (weaker: it is as blind as one looking into it); upgrade when sight out of a darkness is ruled on.
    val darkened = (light == Light.Dark && magicallyDark(at)) || magicallyDark(from)
    return if (darkened) senses.seenInMagicalDarkness(feet) else senses.seenAs(feet, light)
}

/** Where it stands in this fight: null out of one, or with no square. */
internal fun DndState.squareOf(actor: Actor): Square? = combat?.placement?.positions?.get(actor.id)

/** The feet between two squares, 0 when either is missing. */
private fun feet(from: Square?, to: Square?): Int = if (from == null || to == null) 0 else from.feetTo(to)

/**
 * Whether [viewer], standing on [from] (where it stands unless asked of another square), sees [at]: in Bright or Dim
 * Light, and in Darkness only by a sense that reaches it. Being Blinded is asked apart ([blindedTo]).
 */
internal fun DndState.sees(viewer: Actor, at: Square?, senses: SensesOf, from: Square? = squareOf(viewer)): Boolean =
    seenAs(senses.sensesOf(viewer), feet(from, at), at, from) != null

/** Whether [viewer] is Blinded and its Blindsight, if any, doesn't reach [target]. */
internal fun DndState.blindedTo(viewer: Actor, target: Actor, senses: SensesOf): Boolean =
    viewer.has(Condition.Blinded) && !senses.sensesOf(viewer).blindsightReaches(feetBetween(viewer, target))

/**
 * Whether [target] is Invisible to [viewer]: nothing outlines it, and neither Blindsight nor Truesight reaches it. A creature always sees
 * itself.
 */
internal fun DndState.unseenInvisible(target: Actor, viewer: Actor, senses: SensesOf): Boolean =
    target.id != viewer.id && target.has(Condition.Invisible) && !target.isOutlined &&
        !senses.sensesOf(viewer).seesInvisibleAt(feetBetween(viewer, target))

/**
 * Whether [viewer] sees [target] itself: not Blinded to it ([blindedTo]), not kept from it by Invisible ([unseenInvisible],
 * as a creature that hid is), and on a square it sees by the light ([sees]). Total Cover is asked apart ([coverAgainst]).
 */
internal fun DndState.seesCreature(viewer: Actor, target: Actor, senses: SensesOf): Boolean =
    !blindedTo(viewer, target, senses) && !unseenInvisible(target, viewer, senses) &&
        sees(viewer, squareOf(target), senses)
