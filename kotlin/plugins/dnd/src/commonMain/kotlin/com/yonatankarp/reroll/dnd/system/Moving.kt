package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.LongJump
import com.yonatankarp.reroll.dnd.grid.Terrain
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

/**
 * The feet this creature can still move this turn: the speed it walks at, and that again for each Dash it took, less
 * what it has moved, none while it is held in place or has no square.
 */
internal fun Actor.feetLeft(state: DndState, rulebook: Rulebook): Int {
    val combat = state.combat ?: return 0
    if (isHeldInPlace || combat.placement.positions[id] == null) return 0
    val speed = walkSpeed(rulebook)
    return maxOf(0, speed + took(Tactic.Dash) * speed - combat.moved(id))
}

/**
 * Every square this creature can move to this turn, each at its cheapest. Walls and the creatures it can't pass
 * through stop it, and it can't stop where another stands. It can pass an ally, a creature at 0 Hit Points or an
 * Incapacitated one, though a foe's square is difficult terrain, and it can Long Jump over difficult terrain. Prone,
 * it crawls at double the cost. Frightened, it won't end a move nearer what frightens it.
 */
internal fun Actor.squaresToMove(state: DndState, rulebook: Rulebook): List<Terrain.Reach> {
    val combat = state.combat ?: return emptyList()
    val from = combat.placement.positions[id] ?: return emptyList()
    val others = state.actors.values.filter { it.id != id && !it.isDead }
        .mapNotNull { other -> combat.placement.positions[other.id]?.let { other to it } }
    val passable = { other: Actor -> other.side == side || other.isDown || other.isIncapacitated }
    val walls = combat.terrain.walls.squares
    val blocked = walls + others.filter { (other, _) -> !passable(other) }.map { it.second }
    val occupied = walls + others.map { it.second }
    val costly = others.filter { (other, _) -> other.side != side && passable(other) }.map { it.second }.toSet()
    val ground = if (costly.isEmpty()) combat.terrain else combat.terrain.withDifficult(costly)
    val cost = if (has(Condition.Prone)) CRAWLING else 1
    val feet = feetLeft(state, rulebook) / cost / SQUARE * SQUARE
    if (feet <= 0) return emptyList()
    val fears = fearSources(state).mapNotNull { combat.placement.positions[it] }
    return ground.reachable(from, feet, blocked, occupied, squeeze = false, jump = longJump(rulebook))
        .map { if (cost == 1) it else Terrain.Reach(it.square, it.feet * cost, it.path) }
        .filter { reach -> fears.none { reach.square.feetTo(it) < from.feetTo(it) } }
}

/**
 * Its walking speed: its character's in the armour it wears, or its stat block's, 5 feet less for each level of
 * Exhaustion, and never below 0.
 */
internal fun Actor.walkingSpeed(rulebook: Rulebook): Int =
    maxOf(0, (build?.speedIn(armourWorn(rulebook)) ?: statBlock(rulebook).speed) - EXHAUSTED_BY * exhaustion.levels)

/** The speed it walks at now: its walking speed, 10 feet less while it is Slowed, and never below 0. */
internal fun Actor.walkSpeed(rulebook: Rulebook): Int {
    val slowed = effects.any { it.what == ActiveEffect.What.Changes(Modifier.Slowed) }
    return maxOf(0, walkingSpeed(rulebook) - if (slowed) SLOWED_BY else 0)
}

/** Its Long Jump: its Strength score in feet after a 10-foot run-up, half that from standing. */
private fun Actor.longJump(rulebook: Rulebook): LongJump {
    val strength = (build?.abilities ?: statBlock(rulebook).stats().abilities)[Ability.Strength].value
    return LongJump(standing = strength / 2, running = strength, runUp = RUN_UP)
}

/** Who frightens it in this fight: each living creature in the fight, other than itself, whose fear is on it. */
private fun Actor.fearSources(state: DndState) = effects
    .filter { it.what == ActiveEffect.What.Has(Condition.Frightened) && it.caster != id }
    .mapNotNull { state.actors[it.caster] }
    .filter { !it.isDead }
    .map { it.id }

private const val SQUARE = 5

private const val SLOWED_BY = 10

private const val EXHAUSTED_BY = 5

private const val CRAWLING = 2

private const val RUN_UP = 10
