package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.SQUARE_FEET
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverBetween
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Where a spell's area can be aimed, and whom it catches there.

/** A [square] an area can be aimed at, the creatures it would have [caught] there, and what that [score]s for its caster. */
internal class AreaAim(val square: Square, caught: List<Actor>, val score: Int) {
    val caught: List<Actor> = caught.toList()
}

/**
 * Where [caster] can aim [spell]'s [area], with whom it would catch there ([caughtBy], so never one behind Total Cover
 * from where it spreads) among those its side knows of, the best for the caster first and the first of equals
 * first; none for a caster with no square. A sphere is aimed at any square
 * on the map within the spell's range (row by row), catching every creature in it, the caster too, scored as a cube
 * from the caster is; a sphere of the caster's choice catches foes alone (those the caster sees, for a spell of seen
 * creatures), each counting 1 (a foe caught is always one
 * still standing: a foe at 0 Hit Points is dead). A cube from the caster is aimed at one of the caster's neighbours on
 * the map, clockwise from north, catching every creature in it: each foe counts 1, and each of the caster's own side 2
 * against (the caster itself stands outside its own cube). A cube of rough ground is aimed at any square within the
 * spell's range (row by row), catching every creature in it but the caster, scored as a cube from the caster is. A cone
 * or a line from the caster is aimed toward any square but its own within the area's length (row by row), catching every
 * creature in it, scored as a cube from the caster is. None where it would catch a creature its side knows of that has
 * the caster Charmed, which the Charmed can't target.
 */
// shortcut: a cone or a line points only toward the middle of a square on the map within its length, though printed to
// point any way its caster likes (weaker, a way between two squares or toward one off the map may catch one foe more),
// upgrade when the player aims an area by its angle.
internal fun DndState.aimsFor(caster: Actor, spell: Spell, area: Spell.Resolution.Save.Area, rulebook: Rulebook): List<AreaAim> {
    val combat = combat ?: return emptyList()
    val origin = combat.placement.positions[caster.id] ?: return emptyList()
    val known = knownBy(caster.side, rulebook)
    val grid = combat.placement.grid
    val squares = when (area) {
        is Spell.Resolution.Save.Sphere, is Spell.Resolution.Save.RoughCube -> squaresWithin(spell.range, origin)
        is Spell.Resolution.Save.Cube -> Direction.entries.filter { origin.x + it.dx in 0 until grid.width && origin.y + it.dy in 0 until grid.height }
            .map { Square(origin.x + it.dx, origin.y + it.dy) }
        is Spell.Resolution.Save.Cone, is Spell.Resolution.Save.Line -> squaresWithin(spell.range, origin) - origin
    }
    // Scored on whom the area would catch there ([caughtBy]), so the aim never weighs a creature the cast spares.
    val aims = squares.mapNotNull { square ->
        val caught = caughtBy(caster, spell, area, square, rulebook).filter(known)
        if (caught.any(caster::charmedBy)) return@mapNotNull null
        AreaAim(square, caught, if (area is Spell.Resolution.Save.Sphere && area.chosen) caught.size else scoreOf(caster, caught))
    }
    return aims.sortedByDescending { it.score }
}

/**
 * Whom [caster]'s [area] of [spell] aimed at [square] catches, in the Initiative order: the creatures alive within
 * it, not one behind Total Cover from where it spreads, the one of its [Area.pointsOfOrigin] that catches the best for
 * the caster ([fromTheBest], scored on those its side knows of); of either side (the caster too in a sphere, but a
 * cube of rough ground never its caster), but in a sphere of the caster's choice only its foes, seen or not unless the
 * spell chooses only those its caster sees ([choosableBy]), and never one that has the caster Charmed.
 */
internal fun DndState.caughtBy(caster: Actor, spell: Spell, area: Spell.Resolution.Save.Area, square: Square, rulebook: Rulebook): List<Actor> {
    val within = areaOf(caster, area, square)
    val chosen = choosableBy(caster, spell, rulebook)
    // A cone or a line spreads from its caster, and a cube from a face toward its caster, so lines from there are
    // reckoned from the caster's own square, and a wall on the square aimed at is in the way.
    val from = when (area) {
        is Spell.Resolution.Save.Sphere -> square
        is Spell.Resolution.Save.Cube, is Spell.Resolution.Save.RoughCube, is Spell.Resolution.Save.Cone, is Spell.Resolution.Save.Line ->
            squareOf(caster) ?: square
    }
    return fromTheBest(caster, within.pointsOfOrigin, knownBy(caster.side, rulebook)) { point ->
        val caught = everyoneIn().filter { creature -> checkNotNull(squareOf(creature)) in within && unwalled(caster, from, creature, point) }
        when (area) {
            is Spell.Resolution.Save.Sphere -> caught.filter { creature -> !area.chosen || (creature.side != caster.side && chosen(creature) && !caster.charmedBy(creature)) }
            is Spell.Resolution.Save.Cube, is Spell.Resolution.Save.Cone, is Spell.Resolution.Save.Line -> caught
            is Spell.Resolution.Save.RoughCube -> caught.filter { creature -> creature.id != caster.id }
        }
    }
}

/** The [points] on the fight's map, edges included: a cube that spills past the map's edge has faces off it. */
internal fun DndState.onTheMap(points: List<Pair<Double, Double>>): List<Pair<Double, Double>> {
    val grid = checkNotNull(combat).placement.grid
    return points.filter { (x, y) -> x in 0.0..grid.width.toDouble() && y in 0.0..grid.height.toDouble() }
}

/**
 * Whom [caster]'s area catches from the one of its [points] of origin on the map ([onTheMap]) that scores best for the
 * caster ([scoreOf], on those [counted] alone), the first of equals: a point picked once for the whole cast, never
 * anew for each creature. No one where no point lies on the map, since lines from anywhere else could catch more than
 * a point the rules allow.
 */
internal fun DndState.fromTheBest(
    caster: Actor,
    points: List<Pair<Double, Double>>,
    counted: (Actor) -> Boolean,
    caughtFrom: (Pair<Double, Double>) -> List<Actor>,
): List<Actor> = onTheMap(points).map(caughtFrom).maxByOrNull { caught -> scoreOf(caster, caught.filter(counted)) }.orEmpty()

/**
 * The squares of the fight's map [caster]'s [area] aimed at [square] spans, whoever stands there: a sphere's at least
 * half within its radius of the corner south-east of the square ([Area.Shape.Sphere]), a cube of rough ground's
 * centred on it, a cube from the caster's just past the caster toward its neighbour [square], and a cone's or a line's
 * from the caster toward [square].
 */
internal fun DndState.areaSquares(caster: Actor, area: Spell.Resolution.Save.Area, square: Square): Set<Square> {
    val within = areaOf(caster, area, square)
    // Only the squares round the one aimed at, a square past the area's size each way, are looked at, never the whole map.
    val grid = checkNotNull(combat).placement.grid
    // The span's + 1 is never needed, as the span already reaches the area's edge; it stays as harmless slack.
    val span = when (area) {
        is Spell.Resolution.Save.Sphere -> area.radius
        is Spell.Resolution.Save.RoughCube -> area.side
        is Spell.Resolution.Save.Cube -> area.side
        // A cone is half its length to each side at its end, and a line half its width.
        is Spell.Resolution.Save.Cone -> area.length + area.length / 2
        is Spell.Resolution.Save.Line -> area.length + area.width
    } / SQUARE_FEET + 1
    val rows = maxOf(0, square.y - span)..minOf(grid.height - 1, square.y + span)
    val columns = maxOf(0, square.x - span)..minOf(grid.width - 1, square.x + span)
    return rows.flatMap { y -> columns.map { x -> Square(x, y) } }.filterTo(mutableSetOf()) { it in within }
}

/** Where [caster]'s [area] aimed at [square] lies, from the caster's square (or from the square aimed at, for a caster with none). */
private fun DndState.areaOf(caster: Actor, area: Spell.Resolution.Save.Area, square: Square): Area = when (area) {
    is Spell.Resolution.Save.Sphere -> Area.aimedAt(Area.Shape.Sphere(area.radius), squareOf(caster) ?: square, square)
    is Spell.Resolution.Save.RoughCube -> Area.aimedAt(Area.Shape.Cube(area.side), squareOf(caster) ?: square, square)
    is Spell.Resolution.Save.Cube -> {
        val origin = checkNotNull(squareOf(caster)) { "${caster.id.value} aims from no square" }
        val toward = checkNotNull(Direction.between(origin, square)) { "A cube from its caster is aimed at a neighbour" }
        Area.fromSelf(Area.Shape.Cube(area.side), origin, toward)
    }
    is Spell.Resolution.Save.Cone -> Area.aimedAt(Area.Shape.Cone(area.length), squareOf(caster) ?: square, square)
    is Spell.Resolution.Save.Line -> Area.aimedAt(Area.Shape.Line(area.length, area.width), squareOf(caster) ?: square, square)
}

/**
 * Whether [creature] is not behind Total Cover from [square], where [caster]'s area spreads from: from its [point] of
 * origin alone where it has one, one of the area's [Area.pointsOfOrigin].
 */
internal fun DndState.unwalled(caster: Actor, square: Square, creature: Actor, point: Pair<Double, Double>? = null): Boolean =
    coverBetween(square, checkNotNull(squareOf(creature)), setOf(caster.id, creature.id), point) != Cover.Total

/** The squares of the fight's map within [feet] of [origin], row by row. */
private fun DndState.squaresWithin(feet: Int, origin: Square): List<Square> {
    val grid = checkNotNull(combat).placement.grid
    return (0 until grid.height).flatMap { y -> (0 until grid.width).map { x -> Square(x, y) } }.filter { origin.feetTo(it) <= feet }
}

/** The squares of the fight's map a cube of [side] feet aimed at [at] spans. */
internal fun DndState.cubeSquares(side: Int, at: Square): Set<Square> {
    val grid = checkNotNull(combat).placement.grid
    val cube = Area.aimedAt(Area.Shape.Cube(side), at, at)
    return (0 until grid.height).flatMap { y -> (0 until grid.width).map { x -> Square(x, y) } }.filterTo(mutableSetOf()) { it in cube }
}

/** Who an area aimed at a square catches, in words: "catches g1 and g2", or "catches nobody". */
internal fun describeCaught(caught: List<ActorId>): String {
    val names = caught.map { it.value }
    return when (names.size) {
        0 -> "catches nobody"
        1 -> "catches ${names.single()}"
        else -> "catches ${names.dropLast(1).joinToString(", ")} and ${names.last()}"
    }
}

/** What catching [caught] scores for [caster]: each foe 1, each of its own side 2 against. */
private fun scoreOf(caster: Actor, caught: List<Actor>): Int = caught.sumOf { if (it.side == caster.side) OWN_SIDE else 1 }

/** Everyone in the fight an area could catch, in the Initiative order: the living, with a square. */
internal fun DndState.everyoneIn(): List<Actor> = combat?.order.orEmpty().map(actors::getValue)
    .filter { !it.isDead && squareOf(it) != null }

private const val OWN_SIDE = -2
