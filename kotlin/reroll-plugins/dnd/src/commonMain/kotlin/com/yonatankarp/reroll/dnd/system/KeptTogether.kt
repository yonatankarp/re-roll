package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.Together
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Where the foes a caster chooses for a save kept together may stand.

/**
 * The creatures [caster] may hold picked or add to [picked] for [spell], whose foes are kept [together], in the
 * Initiative order. Near the first: with none picked, any in reach; after, those of the spell's side within the feet
 * of the first (itself among them), not behind Total Cover from it, wherever they stand from the caster. Within each
 * other: those in reach within the feet of every one picked (the picks among them). In a cube: those with a square that
 * fit with every one picked inside one cube aimed at a square of the map within the spell's range.
 */
internal fun DndState.keptWith(caster: Actor, spell: Spell, together: Together, picked: List<ActorId>, rulebook: Rulebook): List<Actor> =
    when (together) {
        is Together.NearTheFirst -> {
            val first = picked.firstOrNull()?.let(actors::getValue)
            if (first == null) {
                inReachOf(caster, spell, spell.side, rulebook)
            } else {
                // The first stands 0 feet from itself, so it stays.
                onSide(caster, spell.side, rulebook).filter { feetBetween(first, it) <= together.feet && coverAgainst(first, it) != Cover.Total }
            }
        }
        is Together.WithinEachOther -> {
            val held = picked.map(actors::getValue)
            inReachOf(caster, spell, spell.side, rulebook).filter { creature -> held.all { feetBetween(it, creature) <= together.feet } }
        }
        is Together.InACube -> {
            val held = picked.map(actors::getValue)
            onSide(caster, spell.side, rulebook).filter { creature ->
                squareOf(creature) != null && cubesHolding(caster, spell, together, held + creature).isNotEmpty()
            }
        }
    }

/**
 * Those of [picked] still kept [together]: near the first, none when the first is out of reach (as one past range is
 * once the first before it is taken back), else those within its feet; within each other or in a cube, all, as fewer
 * still fit.
 */
internal fun DndState.keptPicks(caster: Actor, spell: Spell, together: Together, picked: List<ActorId>, rulebook: Rulebook): List<ActorId> {
    val first = picked.firstOrNull() ?: return picked
    return when (together) {
        is Together.NearTheFirst -> if (inReachOf(caster, spell, spell.side, rulebook).none { it.id == first }) {
            emptyList()
        } else {
            val kept = keptWith(caster, spell, together, listOf(first), rulebook).map { it.id }.toSet()
            picked.filter { it in kept }
        }
        is Together.WithinEachOther, is Together.InACube -> picked
    }
}

/**
 * The squares of the map a cube kept [together] for [caster]'s [spell] can be aimed at, within the spell's range, that
 * hold every one of [held], none of them behind Total Cover from it, row by row; with none held, every square in range.
 * None where one of them, or the caster, has no square.
 */
internal fun DndState.cubesHolding(caster: Actor, spell: Spell, together: Together.InACube, held: List<Actor>): List<Square> {
    val grid = combat?.placement?.grid ?: return emptyList()
    val origin = squareOf(caster) ?: return emptyList()
    val at = held.map { squareOf(it) ?: return emptyList() }
    val cube = Area.Shape.Cube(together.side)
    // A cube spans its squares from the first along each row and column; the aim lies that far past the first.
    val past = (cube.squares - 1) / 2
    val xs = if (at.isEmpty()) 0 until grid.width else (at.maxOf { it.x } - cube.squares + 1 + past)..(at.minOf { it.x } + past)
    val ys = if (at.isEmpty()) 0 until grid.height else (at.maxOf { it.y } - cube.squares + 1 + past)..(at.minOf { it.y } + past)
    return ys.flatMap { y -> xs.map { x -> x to y } }
        .filter { (x, y) -> x in 0 until grid.width && y in 0 until grid.height }
        .map { (x, y) -> Square(x, y) }
        .filter { origin.feetTo(it) <= spell.range }
        .filter { aim -> held.all { unwalled(caster, aim, it) } }
}

/**
 * The creatures the rules pick from next for [caster]'s [spell], kept [together], having [picked] those so far, among
 * the [eligible], to strike as many as they can of the [count] it strikes; each foe struck counts the same, as an
 * area's do. Near the first, with none picked: those in reach that keep the most eligible within the feet of them
 * (themselves counted, at most [count]); after, the eligible [keptWith] the first. Within each other: the eligible
 * [keptWith] every one picked that belong to the most of them (at most [count] all told) all within the feet of each
 * other. In a cube: the eligible inside the
 * cube that holds every one picked and the most of the eligible besides (at most [count] all told), the first such aim
 * row by row of equals. The rules then take the first of these as [nextTarget] orders them.
 */
internal fun DndState.keptPool(
    caster: Actor,
    spell: Spell,
    together: Together,
    picked: List<ActorId>,
    count: Int,
    eligible: (Actor) -> Boolean,
    rulebook: Rulebook,
): List<Actor> = when (together) {
    is Together.NearTheFirst -> if (picked.isNotEmpty()) {
        keptWith(caster, spell, together, picked, rulebook).filter(eligible)
    } else {
        val firsts = inReachOf(caster, spell, spell.side, rulebook).filter(eligible)
        val kept = firsts.associateWith { minOf(count, keptWith(caster, spell, together, listOf(it.id), rulebook).count(eligible)) }
        val most = kept.values.maxOrNull()
        firsts.filter { kept[it] == most }
    }
    is Together.WithinEachOther -> {
        val open = keptWith(caster, spell, together, picked, rulebook).filter(eligible)
        val room = count - picked.size
        val most = open.associateWith { mostWithin(together.feet, listOf(it), open - it, room) }
        val best = most.values.maxOrNull()
        open.filter { most[it] == best }
    }
    is Together.InACube -> {
        val others = onSide(caster, spell.side, rulebook).filter(eligible)
        val cube = Area.Shape.Cube(together.side)
        val inside = { aim: Square ->
            others.filter { squareOf(it)?.let { at -> at in Area.aimedAt(cube, aim, aim) } == true && unwalled(caster, aim, it) }
        }
        val best = cubesHolding(caster, spell, together, picked.map(actors::getValue)).maxByOrNull { minOf(count - picked.size, inside(it).size) }
        best?.let(inside).orEmpty()
    }
}

/**
 * How many of [kept] and [rest] at most stand all within [feet] of each other, [kept] among them, up to [room]: sets
 * are tried depth first in the order given, passing over those that could not beat the best found. With no set of
 * [room], every set lies in one box [feet] across of fewer than [room] creatures, so a 30-foot keeping of nine tries
 * at most some 49 boxes of 2^8 sets for each creature.
 * shortcut: past [SETS_TRIED] sets it keeps the best found so far (the first tried is taken greedily in the order
 * given), so a crowd may count fewer than fit; raise it if the bot is seen to pick a smaller group than fits.
 */
private fun DndState.mostWithin(feet: Int, kept: List<Actor>, rest: List<Actor>, room: Int): Int {
    var left = SETS_TRIED
    fun tried(kept: List<Actor>, rest: List<Actor>): Int {
        left--
        if (kept.size >= room) return room
        val fits = rest.filter { creature -> kept.all { feetBetween(it, creature) <= feet } }
        var most = kept.size
        for ((place, next) in fits.withIndex()) {
            // A set from here holds at most the fits left; it can't beat the best once those can't.
            if (left <= 0 || kept.size + fits.size - place <= most) break
            most = maxOf(most, tried(kept + next, fits.drop(place + 1)))
            if (most == room) break
        }
        return most
    }
    return tried(kept, rest)
}

private const val SETS_TRIED = 20_000
