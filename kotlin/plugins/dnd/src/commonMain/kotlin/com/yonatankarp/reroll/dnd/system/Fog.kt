package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Cover
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.Terrain
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// The fog of war on a battle map cropped from a picture: what the party sees now and has seen of the picture, and
// which foes it knows of. The party's side knows only what it sees; the monsters, as the DM's side, know everything.

/** What a step of the rules gives: what happened, and what comes next. */
internal typealias Stepped = SystemResult<DndEvent, DndFrame, DndResume>

/** What the party sees right now: the [squares] in its sight, and the [foes] it sees. */
internal class PartySight(val squares: Set<Square>, val foes: Set<ActorId>)

/** Whether this fight hides from the party what it has not seen: one on a map cropped from a picture. */
internal val DndState.fogged: Boolean get() = combat?.picture != null

/**
 * The squares in line of sight from [from], walls and all, found outward from it: a square counts unless it has Total
 * Cover from there, and only open squares lead on.
 */
private fun Terrain.lineOfSight(from: Square): Set<Square> {
    val seen = mutableSetOf(from)
    val tried = mutableSetOf(from)
    val open = ArrayDeque(listOf(from))
    while (open.isNotEmpty()) {
        val at = open.removeLast()
        for (dy in -1..1) {
            for (dx in -1..1) {
                val x = at.x + dx
                val y = at.y + dy
                if (x < 0 || y < 0 || x >= grid.width || y >= grid.height) continue
                val next = Square(x, y)
                if (!tried.add(next) || cover(from, next, emptySet()) == Cover.Total) continue
                seen += next
                if (next !in walls.squares) open.addLast(next)
            }
        }
    }
    return seen
}

/** The squares [viewer] sees standing on [at]: those in line of sight, and of them only those it sees by the light. */
private fun DndState.seenFrom(viewer: Actor, at: Square, rulebook: Rulebook): Set<Square> {
    val terrain = combat?.terrain ?: return emptySet()
    val sight = terrain.lineOfSight(at)
    return if (terrain.allBright) sight else sight.filterTo(mutableSetOf()) { sees(viewer, it, rulebook, from = at) }
}

/**
 * What the party sees now, fog or none: every square each party member standing on the map sees, and each foe on the
 * map it sees, on a square in that sight or along a line either way between it and a party member who sees its
 * square. A foe that hid is seen only by a party member whose Blindsight or Truesight reaches it.
 */
internal fun DndState.partySight(rulebook: Rulebook): PartySight {
    val combat = combat ?: return PartySight(emptySet(), emptySet())
    val positions = combat.placement.positions
    val viewers = actors.values.filter { it.side == Actor.Side.Party && !it.isDown }
        .mapNotNull { viewer -> positions[viewer.id]?.let { viewer to it } }
    val squares = viewers.flatMapTo(mutableSetOf()) { (viewer, at) -> seenFrom(viewer, at, rulebook) }
    fun inView(at: Square) = viewers.any { (viewer, from) ->
        (combat.terrain.cover(from, at, emptySet()) != Cover.Total ||
            combat.terrain.cover(at, from, emptySet()) != Cover.Total) && sees(viewer, at, rulebook)
    }
    val foes = mutableSetOf<ActorId>()
    for (foe in actors.values) {
        val at = positions[foe.id]
        if (foe.side == Actor.Side.Party || at == null) continue
        val found = viewers.any { (viewer, _) -> viewer.senses(rulebook).seesInvisibleAt(feetBetween(viewer, foe)) }
        if (foe.hiddenAt != null && !found) continue
        if (at in squares || inView(at)) {
            foes += foe.id
            squares += at
        }
    }
    return PartySight(squares, foes)
}

/**
 * Who [side] knows of: the monsters know everyone, and so does the party in a fight with no fog; in fog the
 * party knows itself and the foes it sees now.
 */
internal fun DndState.knownBy(side: Actor.Side, rulebook: Rulebook): (Actor) -> Boolean {
    if (side != Actor.Side.Party || !fogged) return { true }
    val seen = partySight(rulebook).foes
    return { it.side == Actor.Side.Party || it.id in seen }
}

/**
 * [result] with what the party sees for the first time once its events land, as one more event: what it sees then, and
 * for each party member that walked, what it saw from each square of the way. Then, if the party now sees a foe it
 * did not, the fight's share of damage weighed again on the foes it sees, kept only if lower. Nothing is added to a
 * step with no events, nor in a fight with no fog.
 */
internal fun DndState.revealing(result: Stepped, rulebook: Rulebook): Stepped {
    val events = result.events
    val starts = events.any { it.own?.startsAFight == true }
    if (events.isEmpty() || (!fogged && !starts)) return result
    val after = events.fold(this) { state, it -> it.own?.let(state::apply) ?: state }
    val picture = after.combat?.picture ?: return result
    val seen = after.partySight(rulebook).squares.toMutableSet()
    for (occurrence in events) {
        val moved = occurrence.own?.moved ?: continue
        val walker = actors[moved.actor] ?: continue
        val walked = after.actors[moved.actor] ?: continue
        if (walker.side != Actor.Side.Party || moved.feet <= 0) continue
        val path = walker.squaresToMove(this, rulebook).find { it.reach.square == moved.to }?.reach?.path.orEmpty()
        path.forEach { seen += after.seenFrom(walked, it, rulebook) }
    }
    val known = after.revealed[picture.id].orEmpty()
    val cells = seen.map { Square(it.x + picture.corner.x, it.y + picture.corner.y) }
        .filterTo(mutableSetOf()) { it !in known }
    val added = listOfNotNull(
        cells.takeIf { it.isNotEmpty() }?.let { Occurrence.Own(DndEvent.SquaresSeen(picture.id, it)) },
        reweighed(after, rulebook)?.let { Occurrence.Own(it) },
    )
    return if (added.isEmpty()) result else SystemResult(events + added, result.next)
}

/**
 * The fight's share of damage weighed again when the party in [after] sees a foe it did not see here: weighed at the
 * difficulty's own share on all the foes it sees then, and kept only if lower than the fight's.
 */
private fun DndState.reweighed(after: DndState, rulebook: Rulebook): DndEvent.DamageShareLowered? {
    val combat = after.combat ?: return null
    val earlier = if (this.combat != null) partySight(rulebook).foes else emptySet()
    if (after.partySight(rulebook).foes.none { it !in earlier }) return null
    val current = combat.partyShare?.fraction ?: after.difficulty.share.fraction
    val share = after.unweighed().weighedShare(rulebook) ?: return null
    return if (share.fraction < current - LEEWAY) DndEvent.DamageShareLowered(share) else null
}

/**
 * Where a party member steps when it sees no foe but the fight goes on: along the shortest walk to the nearest square
 * the party doesn't see now, as far as it can go this turn. Null in a fight with no fog, for a monster, with no foe
 * standing, or with nowhere left to look.
 */
internal fun DndState.searchStep(actor: Actor, rulebook: Rulebook): Square? {
    val combat = combat ?: return null
    val here = combat.placement.positions[actor.id] ?: return null
    if (actor.side != Actor.Side.Party || !fogged) return null
    if (combat.order.map(actors::getValue).none { it.side != actor.side && !it.isDown }) return null
    val seen = partySight(rulebook).squares
    val walls = combat.terrain.walls.squares
    val nearest = combat.terrain.reachable(here, Int.MAX_VALUE, walls, emptySet(), squeeze = false, jump = null)
        .filter { it.square !in seen }
        .minByOrNull { it.feet } ?: return null
    val moves = actor.squaresToMove(this, rulebook).map { it.reach.square }.toSet()
    return nearest.path.reversed().firstOrNull { it in moves }
}

/** How much less a share must be to count as lower, so that the same share weighed twice is never lower. */
private const val LEEWAY = 1e-9

/** The rules' own event this occurrence holds; null for a narrative one. */
private val Occurrence<DndEvent>.own: DndEvent?
    get() = when (this) {
        is Occurrence.Own -> event
        is Occurrence.Told -> null
    }

/** Whether this event starts a fight. */
private val DndEvent.startsAFight: Boolean
    get() = when (this) {
        is DndEvent.CombatStarted -> true
        is DndEvent.Damaged, is DndEvent.RollReported, is DndEvent.Healed, is DndEvent.DeathSaveRolled,
        is DndEvent.TreasureFound, is DndEvent.BudgetSpent, is DndEvent.OncePerTurnUsed, is DndEvent.DamageShareLowered,
        is DndEvent.TempHpGained, is DndEvent.Stabilized, is DndEvent.EffectAdded, is DndEvent.EffectEnded,
        is DndEvent.ConditionRemoved, is DndEvent.ExhaustionChanged, is DndEvent.ExhaustedToDeath,
        is DndEvent.ActionRegained, is DndEvent.ReactionRegained, is DndEvent.ResourceSpent,
        is DndEvent.ResourceRestored, is DndEvent.GearChanged, is DndEvent.GoldSpent, is DndEvent.CharacterChosen,
        is DndEvent.InspirationGranted, is DndEvent.InspirationSpent, is DndEvent.Moved, is DndEvent.SquaresSeen,
        is DndEvent.WeaponThrown, is DndEvent.ItemPickedUp, is DndEvent.Traded, is DndEvent.ItemUsed,
        is DndEvent.Rested, is DndEvent.RestFinished, is DndEvent.SurpriseSet, is DndEvent.ConcentrationStarted,
        is DndEvent.ConcentrationEnded, is DndEvent.CharacterAdvanced, is DndEvent.XpAwarded, DndEvent.TurnAdvanced,
        DndEvent.CombatEnded,
        -> false
    }

/** This event when it is a move; null for any other. */
private val DndEvent.moved: DndEvent.Moved?
    get() = when (this) {
        is DndEvent.Moved -> this
        is DndEvent.Damaged, is DndEvent.RollReported, is DndEvent.Healed, is DndEvent.DeathSaveRolled,
        is DndEvent.TreasureFound, is DndEvent.BudgetSpent, is DndEvent.OncePerTurnUsed, is DndEvent.DamageShareLowered,
        is DndEvent.TempHpGained, is DndEvent.Stabilized, is DndEvent.EffectAdded, is DndEvent.EffectEnded,
        is DndEvent.ConditionRemoved, is DndEvent.ExhaustionChanged, is DndEvent.ExhaustedToDeath,
        is DndEvent.ActionRegained, is DndEvent.ReactionRegained, is DndEvent.ResourceSpent,
        is DndEvent.ResourceRestored, is DndEvent.GearChanged, is DndEvent.GoldSpent, is DndEvent.CharacterChosen,
        is DndEvent.InspirationGranted, is DndEvent.InspirationSpent, is DndEvent.CombatStarted,
        is DndEvent.SquaresSeen, is DndEvent.WeaponThrown, is DndEvent.ItemPickedUp, is DndEvent.Traded,
        is DndEvent.ItemUsed, is DndEvent.Rested, is DndEvent.RestFinished, is DndEvent.SurpriseSet,
        is DndEvent.ConcentrationStarted, is DndEvent.ConcentrationEnded, is DndEvent.CharacterAdvanced,
        is DndEvent.XpAwarded, DndEvent.TurnAdvanced, DndEvent.CombatEnded,
        -> null
    }
