package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.LongJump
import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import kotlin.math.abs

/**
 * The feet this creature can still move this turn: the most of what it can still walk and swim.
 */
internal fun Actor.feetLeft(state: DndState, rulebook: Rulebook): Int = strideLeft(state, rulebook).most

/**
 * What this creature can still move this turn by each speed: the speed, and that again for each Dash it took, less
 * what it has moved by any, none while it is held in place or has no square.
 */
internal fun Actor.strideLeft(state: DndState, rulebook: Rulebook): Stride {
    val combat = state.combat ?: return Stride(0, null)
    if (isHeldInPlace || combat.placement.positions[id] == null) return Stride(0, null)
    fun left(speed: Int) = maxOf(0, speed + took(Tactic.Dash) * speed - combat.moved(id))
    return Stride(left(walkSpeed(rulebook)), swimSpeed(rulebook)?.let(::left))
}

/** Its speeds now, each in full: walking, and swimming where it has a Swim Speed. */
internal fun Actor.fullStride(rulebook: Rulebook): Stride = Stride(walkSpeed(rulebook), swimSpeed(rulebook))

/** The feet a move may take by walking and, with a Swim Speed, by swimming (null without one). */
internal data class Stride(val walk: Int, val swim: Int?) {
    /** The farther of the two. */
    val most: Int get() = maxOf(walk, swim ?: 0)

    /** Each of the two, halved. */
    fun half(): Stride = Stride(walk / 2, swim?.let { it / 2 })
}

/**
 * Every square this creature can move to this turn, or with the feet it has [left] to move, each at its cheapest. Walls and the creatures it can't pass
 * through stop it, and it can't stop where another stands. It can pass an ally, a creature at 0 Hit Points or an
 * Incapacitated one, a Tiny one, one two sizes or more larger or smaller than itself, and those its [Passage] lets it,
 * walls among them where it says so, though a foe's square is difficult terrain unless the foe is Tiny (every
 * creature's and every wall it passes, where its passage is costly), and so is the ground a
 * spell roughened ([ground]); it cuts a corner of the walls only where it passes walls or squeezes through narrow gaps,
 * and it can Long Jump over difficult terrain (never one that passes walls). With a Climb Speed it also climbs, crossing the map's difficult terrain and
 * the roughened ground at no extra cost, and each square is reached the
 * cheaper way, walking where both cost the same. In deep water it swims, by its Swim Speed where it has one and at an
 * extra cost where it has none. Prone, it crawls at double the cost. Frightened, it won't end a move
 * nearer what frightens it.
 *
 * Grappling, it drags those it holds wherever it ends more than 5 feet from any of them, at double the cost (triple
 * while Prone), and walks farther, or where they have no room, only by letting go.
 */
internal fun Actor.squaresToMove(state: DndState, rulebook: Rulebook, left: Stride = strideLeft(state, rulebook)): List<Walk> {
    val combat = state.combat ?: return emptyList()
    val from = combat.placement.positions[id] ?: return emptyList()
    val others = state.actors.values.filter { it.id != id && !it.isDead }
        .mapNotNull { other -> combat.placement.positions[other.id]?.let { other to it } }
    val size = size(rulebook)
    val passage = passage(rulebook)
    val passable = { other: Actor ->
        val theirs = other.size(rulebook)
        other.side == side || other.isDown || other.isIncapacitated || roomToPass(size, theirs) || passage?.passes(size, theirs) == true
    }
    val walls = combat.terrain.walls.squares
    val throughWalls = passage?.walls == true
    val squeeze = throughWalls || passage?.squeeze == true
    val blocked = (if (throughWalls) emptySet() else walls) + others.filter { (other, _) -> !passable(other) }.map { it.second }
    // shortcut: a creature that passes walls never ends a move inside one, so it never takes the damage some print for
    // ending a turn inside an object (weaker than printed); let it stop there when that damage is played.
    val occupied = walls + others.map { it.second }
    val allCostly = passage?.costly == true
    val costly = others.filter { (other, _) -> passable(other) && (allCostly || (other.side != side && other.size(rulebook) != Size.Tiny)) }
        .map { it.second }.toSet() +
        if (throughWalls && allCostly) walls else emptySet()
    val ground = if (costly.isEmpty()) state.ground else state.ground.withDifficult(costly)
    val crawl = if (has(Condition.Prone)) 1 else 0
    // shortcut: one that passes walls makes no Long Jump, so it never leaps through a wall as over difficult terrain
    // (weaker than printed); let it jump when a leap can tell a wall from rough ground.
    val jump = if (throughWalls) null else longJump(rulebook)
    val climbs = build?.passives.orEmpty().contains(Passive.ClimbSpeed)
    val climbing = if (climbs) combat.terrain.withDifficultOnly(costly) else null
    val fears = fearSources(state).mapNotNull { combat.placement.positions[it] }
    val held = heldIn(state)
    fun search(cost: Int, toll: (Square, Square) -> Int): List<Terrain.Reach> {
        val feet = left.walk / cost / SQUARE * SQUARE
        val swim = left.swim?.let { it / cost / SQUARE * SQUARE }
        if (feet <= 0 && (swim ?: 0) <= 0) return emptyList()
        val walked = ground.reachable(from, feet, blocked, occupied, squeeze = squeeze, jump = jump, swim = swim, toll = toll)
        val climbed = climbing?.reachable(from, feet, blocked, occupied, squeeze = squeeze, jump = jump, swim = swim, toll = toll)
            .orEmpty()
        val tolls = { reach: Terrain.Reach -> (listOf(from) + reach.path).zipWithNext().sumOf { (a, b) -> toll(a, b) } }
        fun costing(reach: Terrain.Reach): Terrain.Reach =
            if (cost == 1) reach else Terrain.Reach(reach.square, reach.feet * cost, reach.path, reach.shorter?.let(::costing))
        return cheaper(walked, climbed, tolls).map(::costing)
    }
    val plain = search(1 + crawl, state.provocations(this, rulebook))
    val dragged = if (held.isEmpty()) {
        emptyMap()
    } else {
        search(DRAGGING + crawl, state.provocations(this, rulebook, spared = held.map { it.id }.toSet())).associateBy { it.square }
    }
    return plain
        .map { walk ->
            val near = held.all { walk.square.feetTo(checkNotNull(combat.placement.positions[it.id])) <= BESIDE }
            val drag = dragged[walk.square]
            val dragging = if (near || drag == null) null else state.dragging(drag, from, held)
            dragging?.let { Walk(it.reach, it.dragged, drag?.shorter?.let { way -> state.dragging(way, from, held) }) }
                ?: Walk(walk, emptyList(), walk.shorter?.let { Walk(it, emptyList()) })
        }
        .filter { walk -> fears.none { walk.reach.square.feetTo(it) < from.feetTo(it) } }
}

/**
 * Whether a creature of [own] size may pass through the space of one of [other] size by their sizes alone: a Tiny
 * creature's, or one at least two sizes larger or smaller; never by a size unknown.
 */
private fun roomToPass(own: Size?, other: Size?): Boolean =
    other == Size.Tiny || (own != null && other != null && abs(own.ordinal - other.ordinal) >= TWO_SIZES)

/** What it may move through by a trait of its species or its stat block; null where it has none. */
private fun Actor.passage(rulebook: Rulebook): Passage? =
    build?.passives.orEmpty().filterIsInstance<Passive.MovesThrough>().firstOrNull()?.passage
        ?: statBlockId?.let { rulebook.monster(it) }?.passage

/**
 * Each square of [walked] and [climbed] the way that pays fewer [tolls], then the cheaper, in the order walked, then the
 * squares only climbed to; with the shortest way of either there, then the one paying fewer tolls, as its shorter way
 * where it costs fewer feet.
 */
private fun cheaper(walked: List<Terrain.Reach>, climbed: List<Terrain.Reach>, tolls: (Terrain.Reach) -> Int): List<Terrain.Reach> {
    val best = walked.associateByTo(linkedMapOf()) { it.square }
    val ways = (walked + climbed).groupBy { it.square }.mapValues { (_, reaches) -> reaches.flatMap { listOfNotNull(it, it.shorter) } }
    val better = compareBy<Terrain.Reach>(tolls, { it.feet })
    climbed.forEach { reach -> if (best[reach.square].let { it == null || better.compare(reach, it) < 0 }) best[reach.square] = reach }
    return best.values.map { reach ->
        val shortest = ways.getValue(reach.square).minWith(compareBy<Terrain.Reach>({ it.feet }, tolls))
        Terrain.Reach(reach.square, reach.feet, reach.path, shortest.takeIf { it.feet < reach.feet }?.let { Terrain.Reach(it.square, it.feet, it.path) })
    }
}

/**
 * Its walking speed: its character's in the armour it wears, or its stat block's, 5 feet less for each level of
 * Exhaustion, and never below 0.
 */
fun Actor.walkingSpeed(rulebook: Rulebook): Int =
    maxOf(0, (build?.speedIn(armourWorn(rulebook)) ?: statBlock(rulebook).speed) - EXHAUSTED_BY * exhaustion.levels)

/**
 * The speed it walks at now: its walking speed, 10 feet less while it is Slowed, and never below 0, half of it while
 * its speed is halved; none while something stops it moving.
 */
internal fun Actor.walkSpeed(rulebook: Rulebook): Int = now(walkingSpeed(rulebook))

/**
 * The speed it swims at now, where it has a Swim Speed: its character's equal to the speed it walks at, or its stat
 * block's, less what Exhaustion, Slowed and a halved speed take from every speed; null without one.
 */
internal fun Actor.swimSpeed(rulebook: Rulebook): Int? {
    val build = build
    if (build != null) return walkSpeed(rulebook).takeIf { Passive.SwimSpeed in build.passives }
    val printed = statBlock(rulebook).speeds[Monster.Movement.Swim] ?: return null
    return now(maxOf(0, printed - EXHAUSTED_BY * exhaustion.levels))
}

// A speed as it is now: 10 feet less while Slowed, never below 0, half of that while its speed is halved, rounded
// down, and none while something stops it moving.
private fun Actor.now(speed: Int): Int {
    if (cannotMove) return 0
    val slowed = effects.any { it.what == ActiveEffect.What.Changes(Modifier.Slowed) }
    return halved(maxOf(0, speed - if (slowed) SLOWED_BY else 0))
}

/** [speed] as it is for [this] creature, half of it, rounded down, while its speed is halved. */
internal fun Actor.halved(speed: Int): Int =
    if (effects.any { it.what == ActiveEffect.What.Changes(Modifier.HalfSpeed) }) speed / 2 else speed

/** Whether something stops it moving at all until it ends, as Steady Aim does for the rest of the turn. */
private val Actor.cannotMove: Boolean
    get() = effects.any { it.what == ActiveEffect.What.Changes(Modifier.CannotMove) }

/** Whether a command halts it: on its turn it takes no action or Bonus Action and does not move. */
internal val Actor.isHalted: Boolean
    get() = effects.any { it.what == ActiveEffect.What.Changes(Modifier.Halted) }

/**
 * Its Long Jump: its Strength score in feet after a 10-foot run-up, half that from standing; the higher of its Strength
 * and Dexterity scores with a feature that lets it jump by Dexterity, as Second-Story Work.
 */
private fun Actor.longJump(rulebook: Rulebook): LongJump {
    val abilities = build?.abilities ?: statBlock(rulebook).stats().abilities
    val byDexterity = build?.passives.orEmpty().contains(Passive.JumpsByDexterity)
    val score = if (byDexterity) {
        maxOf(abilities[Ability.Strength].value, abilities[Ability.Dexterity].value)
    } else {
        abilities[Ability.Strength].value
    }
    return LongJump(standing = score / 2, running = score, runUp = RUN_UP)
}

/** Who frightens it in this fight: each living creature in the fight, other than itself, whose fear is on it. */
private fun Actor.fearSources(state: DndState) = effects
    .filter { it.what == ActiveEffect.What.Has(Condition.Frightened) && it.caster != id }
    .mapNotNull { state.actors[it.caster] }
    .filter { !it.isDead }
    .map { it.id }

private const val SQUARE = 5

private const val TWO_SIZES = 2

private const val SLOWED_BY = 10

private const val EXHAUSTED_BY = 5

private const val DRAGGING = 2

private const val BESIDE = 5

private const val RUN_UP = 10
