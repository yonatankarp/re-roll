package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.SQUARE_FEET
import com.yonatankarp.reroll.dnd.grid.STEPS
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.concurrent.Volatile
import kotlin.math.floor
import kotlin.math.sign

/**
 * The ground a fight is on: its grid, its [walls], the squares of difficult terrain, the squares that give half
 * or three-quarters cover to whatever is aimed across them, and the squares in Dim Light and in Darkness (the rest are
 * in Bright Light). Fought under the sky in daylight ([sunlit]), its Bright Light is sunlight. Its water is [shallow],
 * shin- to waist-deep and walked through as Difficult Terrain, or [deep], swum in.
 */
class Terrain(
    val grid: GridSize,
    val walls: Walls,
    difficult: Set<Square>,
    half: Set<Square>,
    threeQuarters: Set<Square>,
    dim: Set<Square> = emptySet(),
    dark: Set<Square> = emptySet(),
    val sunlit: Boolean = false,
    shallow: Set<Square> = emptySet(),
    deep: Set<Square> = emptySet(),
) {
    /** The squares of Difficult Terrain. */
    val difficult: Set<Square> = difficult.toSet()

    /** The squares that give Half Cover. */
    val half: Set<Square> = half.toSet()

    /** The squares that give Three-Quarters Cover. */
    val threeQuarters: Set<Square> = threeQuarters.toSet()

    /** The squares in Dim Light. */
    val dim: Set<Square> = dim.toSet()

    /** The squares in Darkness. */
    val dark: Set<Square> = dark.toSet()

    /** The squares of shallow water, Difficult Terrain to move through. */
    val shallow: Set<Square> = shallow.toSet()

    /** The squares of deep water, where a creature swims. */
    val deep: Set<Square> = deep.toSet()

    /** Whether every square is in Bright Light. */
    val allBright: Boolean get() = dim.isEmpty() && dark.isEmpty()

    // The squares in sight from each square asked so far. The ground never changes, so what is in sight from a square
    // never does, and a fight asks it again for every creature weighed at every turn. A lookup that loses a race to
    // another thread only works it out again.
    @Volatile
    private var sightLines: Map<Square, Set<Square>> = emptyMap()

    /** The squares in line of sight from [from], walls and all. */
    internal fun lineOfSight(from: Square): Set<Square> =
        sightLines[from] ?: sightFrom(from).also { sightLines = sightLines + (from to it) }

    // The squares in line of sight from a square, found outward from it: a square counts unless it has Total Cover from
    // there, and only open squares lead on.
    private fun sightFrom(from: Square): Set<Square> {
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

    /** The light on [square]: Darkness where the map marks it, Dim Light where it marks that, and Bright Light elsewhere. */
    fun light(square: Square): Light = when (square) {
        in dark -> Light.Dark
        in dim -> Light.Dim
        else -> Light.Bright
    }

    /** Whether [square] is in sunlight: in Bright Light on ground fought on under the sky in daylight. */
    fun inSunlight(square: Square): Boolean = sunlit && light(square) == Light.Bright

    /**
     * This ground lit by [sources]: each lights the squares it has a line of sight to, walls blocking it, Bright within
     * its bright feet and at least Dim within its dim feet past them, the brightest light on a square winning over the
     * ground's own. With [dimOnly], each lights no square brighter than Dim.
     */
    fun litBy(sources: List<LightSource>, dimOnly: Boolean = false): Terrain {
        if (sources.isEmpty()) return this
        val bright = mutableSetOf<Square>()
        val dimmed = mutableSetOf<Square>()
        for (source in sources) {
            for (square in lineOfSight(source.at)) {
                val feet = source.at.feetTo(square)
                when {
                    feet <= source.bright && !dimOnly -> bright += square
                    feet <= source.bright + source.dim -> dimmed += square
                }
            }
        }
        return copy(dim = (dim - bright) + ((dark intersect dimmed) - bright), dark = dark - bright - dimmed)
    }

    /** This ground, under the sky in daylight ([sunlit]) or not. */
    fun withSunlight(sunlit: Boolean): Terrain = copy(sunlit = sunlit)

    /** This ground wholly underwater: every square deep water, swum through, and none shallow. */
    fun underwater(): Terrain = copy(
        shallow = emptySet(),
        deep = (0 until grid.width).flatMap { x -> (0 until grid.height).map { y -> Square(x, y) } }.toSet(),
    )

    /**
     * A square a creature can end its move on: what getting there costs, and the squares walked through to it; and a
     * [shorter] way there, for fewer feet but more toll, where the search found one.
     */
    class Reach internal constructor(val square: Square, val feet: Int, path: List<Square>, val shorter: Reach? = null) {
        val path: List<Square> = path.toList()

        init {
            require(shorter == null || (shorter.square == square && shorter.feet < feet && shorter.shorter == null)) {
                "A shorter way to $square costs fewer than $feet feet and has none shorter: $shorter"
            }
        }

        override fun equals(other: Any?): Boolean =
            other is Reach && other.square == square && other.feet == feet && other.path == path && other.shorter == shorter

        override fun hashCode(): Int = listOf(square, feet, path, shorter).hashCode()

        override fun toString(): String = "Reach(square=$square, feet=$feet, path=$path, shorter=$shorter)"

        companion object {
            /** [square], reached for [feet] along [path], or none for a cost below no feet. */
            fun parse(square: Square, feet: Int, path: List<Square>): Reach? =
                if (feet >= 0) Reach(square, feet, path) else null
        }
    }

    /**
     * This ground with the wall corners opened that a fight needs so the [party] isn't boxed in on its start squares:
     * each round opens every corner leading out of where the party can walk, until it can walk to one of the [foes].
     * A party shut in by whole walls stays shut in.
     */
    fun opening(party: List<Square>, foes: List<Square>): Terrain {
        val squares = walls.squares
        var ground = with(Walls(squares, emptySet()))
        while (true) {
            val current = ground
            val region = party.flatMap { start ->
                val walked = current.reachable(
                    start, Int.MAX_VALUE, blocked = squares, occupied = emptySet(), squeeze = false, jump = null,
                )
                listOf(start) + walked.map { it.square }
            }.toSet()
            if (foes.isEmpty() || foes.any { it in region }) return ground
            // A pinch has walls on one diagonal and open squares on the other, one of them where the party walks.
            fun joins(p: Square, q: Square, w1: Square, w2: Square) =
                w1 in squares && w2 in squares && p !in squares && q !in squares && (p in region) != (q in region)
            val out = (1 until grid.height).flatMap { y ->
                (1 until grid.width).mapNotNull { x ->
                    val a = Square(x - 1, y - 1)
                    val b = Square(x, y - 1)
                    val c = Square(x - 1, y)
                    val d = Square(x, y)
                    if (joins(a, d, b, c) || joins(b, c, a, d)) Walls.Corner(x, y) else null
                }
            }
            // No corner found, or (by a mistake here) none that is new: stop instead of going round for ever.
            val opened = ground.walls.openCorners + out
            if (opened == ground.walls.openCorners) return ground
            ground = with(Walls(squares, opened))
        }
    }

    private fun with(walls: Walls) = copy(walls = walls)

    /**
     * Every square a creature at [start] can end a move of [feet] on, each by the way that pays the least [toll], then
     * at its cheapest, in the order first found.
     * It can't enter [blocked] squares nor stop on [occupied] ones, entering difficult terrain or shallow water costs
     * double, and it can't cut a corner of the walls unless it can [squeeze]. With a [jump] it can leap over difficult
     * terrain in a straight line, landing on the first square past it that isn't, for 5 feet a square. In deep water it
     * swims: with a Swim Speed it goes on as far as the feet it can [swim] allow, at the cost it walks at, and
     * without one ([swim] null) every foot costs 1 extra, 2 extra in all where the square is also difficult. Each step
     * counts against the speed it is taken with, so what it has spent already is taken from the other when it
     * goes into or out of the water. A step's [toll] (a leap's from where it sets off to where it lands) adds up along
     * the way, as the Opportunity Attacks leaving a reach provokes. Where a way of fewer feet pays more toll, each square
     * keeps it as its [Reach.shorter], the shortest, then the least toll of those.
     */
    fun reachable(
        start: Square,
        feet: Int,
        blocked: Set<Square>,
        occupied: Set<Square>,
        squeeze: Boolean,
        jump: LongJump?,
        swim: Int? = null,
        toll: (from: Square, to: Square) -> Int = { _, _ -> 0 },
    ): List<Reach> {
        // Each square keeps every way to it that no other beats on both toll and feet: one costing more feet can still
        // go farther for less toll.
        class Way(val square: Square, val tolls: Int, val feet: Int, val from: Way?) {
            var beaten = false
        }
        val ways = linkedMapOf(start to mutableListOf(Way(start, 0, 0, null)))
        // Cheapest first, from one bucket per 5 feet spent, since a square costs a multiple of 5 feet.
        val buckets = mutableListOf(mutableListOf(ways.getValue(start).single()))
        fun open(at: Square, square: Square) =
            square in grid && square !in blocked && (squeeze || !walls.cutsCorner(at, square))
        fun reach(square: Square, at: Way, total: Int) {
            val most = if (square in deep && swim != null) swim else feet
            if (total > most) return
            val tolls = at.tolls + toll(at.square, square)
            val known = ways.getOrPut(square) { mutableListOf() }
            if (known.any { it.tolls <= tolls && it.feet <= total }) return
            known.filter { it.tolls >= tolls && it.feet >= total }.forEach {
                it.beaten = true
                known.remove(it)
            }
            val way = Way(square, tolls, total, at)
            known += way
            while (buckets.size <= total / SQUARE_FEET) buckets += mutableListOf<Way>()
            buckets[total / SQUARE_FEET] += way
        }

        // Over the difficult squares ahead, onto the first square past them that isn't, if the jump is long enough.
        fun leap(start: Way, dx: Int, dy: Int, jump: LongJump) {
            val length = if (start.feet >= jump.runUp) jump.running else jump.standing
            var at = start.square
            var squares = 1
            while (squares * SQUARE_FEET <= length) {
                val square = at.step(dx, dy) ?: return
                if (!open(at, square)) return
                if (!isDifficult(square)) {
                    if (squares > 1) reach(square, start, start.feet + squares * SQUARE_FEET)
                    return
                }
                at = square
                squares += 1
            }
        }
        var bucket = 0
        while (bucket < buckets.size) {
            for (way in buckets[bucket]) {
                // A way beaten since it was put here is gone on from by the one that beat it.
                if (way.beaten) continue
                for ((dx, dy) in STEPS) {
                    val square = way.square.step(dx, dy) ?: continue
                    if (!open(way.square, square)) continue
                    reach(square, way, way.feet + stepCost(square, swims = swim != null))
                    if (jump != null && isDifficult(square)) leap(way, dx, dy, jump)
                }
            }
            bucket += 1
        }
        return ways.entries
            .filter { (square, known) -> square != start && square !in occupied && known.isNotEmpty() }
            .map { (square, known) ->
                fun Way.walked() = generateSequence(this) { it.from }.map { it.square }.toList().asReversed().drop(1)
                val best = known.minWith(compareBy({ it.tolls }, { it.feet }))
                val shortest = known.minWith(compareBy({ it.feet }, { it.tolls })).takeIf { it.feet < best.feet }
                Reach(square, best.feet, best.walked(), shortest?.let { Reach(square, it.feet, it.walked()) })
            }
    }

    /**
     * The cover a target on [to] has against something coming from [from], as on the DMG's grid: lines from the
     * attacker's best corner to the target square's four corners, each one through a wall being blocked. One or two
     * blocked is half cover, three is three-quarters, four is total. Cover squares and [creatures] standing between
     * the two (not on either end) give at least their own cover; a creature gives half. An area that spreads from one
     * [point] of [from], as a sphere from its corner or a cone from where it leaves the square, draws its lines from
     * that point alone, whole numbers being the grid's lines.
     */
    fun cover(from: Square, to: Square, creatures: Set<Square>, point: Pair<Double, Double>? = null): Cover {
        // Only squares in the box the two span, and a square a point lines start from touches, other than the two
        // themselves, can be in the way: the box runs in whole rows and columns, so either square at a point will do.
        val ends = listOf(from, to) + listOfNotNull(point?.let { (px, py) -> Square(floor(px).toInt(), floor(py).toInt()) })
        val box = (ends.minOf { it.y }..ends.maxOf { it.y }).flatMap { y ->
            (ends.minOf { it.x }..ends.maxOf { it.x }).map { x -> Square(x, y) }
        }.filter { it != from && it != to }
        val nearWalls = box.filter { it in walls.squares }
        val blocked = if (nearWalls.isEmpty()) {
            0
        } else {
            (point?.let(::listOf) ?: corners(from).map { (x, y) -> x.toDouble() to y.toDouble() }).minOf { (cx, cy) ->
                corners(to).count { (tx, ty) ->
                    nearWalls.any { crosses(cx, cy, tx.toDouble(), ty.toDouble(), it) } ||
                        walls.stops(grid, cx, cy, tx.toDouble(), ty.toDouble())
                }
            }
        }
        if (blocked >= 4) return Cover.Total
        fun between(squares: Set<Square>) =
            box.any { it in squares && crosses(from.x + 0.5, from.y + 0.5, to.x + 0.5, to.y + 0.5, it) }
        val fromWalls = if (blocked == 3) Cover.ThreeQuarters else if (blocked > 0) Cover.Half else Cover.None
        val fromSquares = when {
            between(threeQuarters) -> Cover.ThreeQuarters
            between(half) || between(creatures) -> Cover.Half
            else -> Cover.None
        }
        return maxOf(fromWalls, fromSquares)
    }

    /** Whether [square] is difficult terrain, shallow water among it. */
    fun isDifficult(square: Square): Boolean = square in difficult || square in shallow

    // The feet moving into a square costs: 5, double on difficult terrain, and a foot more for each foot swum in deep
    // water by a creature with no Swim Speed, so swimming difficult water costs 2 feet more than the foot.
    private fun stepCost(square: Square, swims: Boolean): Int {
        val walked = if (isDifficult(square)) SQUARE_FEET * 2 else SQUARE_FEET
        return if (square in deep && !swims) walked + SQUARE_FEET else walked
    }

    /**
     * The feet a walk from [start] takes to each square it can reach, round the walls and through difficult terrain,
     * paying no heed to creatures; [start] itself is not among them.
     */
    fun walksFrom(start: Square, swims: Boolean = false): Map<Square, Int> =
        reachable(start, Int.MAX_VALUE, walls.squares, emptySet(), squeeze = false, jump = null, swim = Int.MAX_VALUE.takeIf { swims })
            .associate { it.square to it.feet }

    /** This ground with [more] squares of difficult terrain, as the squares of creatures that hamper a mover. */
    fun withDifficult(more: Set<Square>): Terrain = copy(difficult = difficult + more)

    /**
     * This ground with only [squares] as difficult terrain, as a climber finds it: with no heights on the map, it goes
     * up and over what slows a walker.
     */
    fun withDifficultOnly(squares: Set<Square>): Terrain = copy(difficult = squares)

    /** This ground with [squares] opened: no wall, cover or difficult terrain on them, as when what filled them is gone. */
    fun cleared(squares: Set<Square>): Terrain = Terrain(
        grid = grid,
        walls = Walls(walls.squares - squares, walls.openCorners),
        difficult = difficult - squares,
        half = half - squares,
        threeQuarters = threeQuarters - squares,
        dim = dim,
        dark = dark,
        sunlit = sunlit,
    )

    /** This ground with [squares] walled, as when a door is shut on them. */
    fun walled(squares: Set<Square>): Terrain = with(Walls(walls.squares + squares, walls.openCorners))

    private fun copy(
        walls: Walls = this.walls,
        difficult: Set<Square> = this.difficult,
        dim: Set<Square> = this.dim,
        dark: Set<Square> = this.dark,
        sunlit: Boolean = this.sunlit,
        shallow: Set<Square> = this.shallow,
        deep: Set<Square> = this.deep,
    ) = Terrain(
        grid = grid,
        walls = walls,
        difficult = difficult,
        half = half,
        threeQuarters = threeQuarters,
        dim = dim,
        dark = dark,
        sunlit = sunlit,
        shallow = shallow,
        deep = deep,
    )

    override fun equals(other: Any?): Boolean = other is Terrain && other.grid == grid && other.walls == walls &&
        other.difficult == difficult && other.half == half && other.threeQuarters == threeQuarters &&
        other.dim == dim && other.dark == dark && other.sunlit == sunlit && other.shallow == shallow && other.deep == deep

    override fun hashCode(): Int =
        listOf(grid, walls, difficult, half, threeQuarters, dim, dark, sunlit, shallow, deep).hashCode()

    override fun toString(): String =
        "Terrain(grid=$grid, walls=$walls, difficult=$difficult, half=$half, threeQuarters=$threeQuarters, " +
            "dim=$dim, dark=$dark, sunlit=$sunlit, shallow=$shallow, deep=$deep)"

    /**
     * The squares a creature on [start] is pushed through [feet] straight away from [from], 5 feet at a step, from
     * [start] to where it ends up, stopping before leaving the grid, entering a wall or [blocked] square, or slipping
     * diagonally between two walls; null when it can't move at all, or stands on [from].
     */
    fun pushed(from: Square, start: Square, feet: Int, blocked: Set<Square>): List<Square>? {
        if (start == from) return null
        val dx = (start.x - from.x).sign
        val dy = (start.y - from.y).sign
        val path = mutableListOf(start)
        repeat(feet / SQUARE_FEET) {
            val at = path.last()
            val next = at.step(dx, dy) ?: return path.takeIf { it.size > 1 }
            if (next !in grid || next in walls.squares || next in blocked || walls.cutsCorner(at, next)) {
                return path.takeIf { it.size > 1 }
            }
            path += next
        }
        return path.takeIf { it.size > 1 }
    }

    /**
     * The squares a creature on [start] is pulled through, up to [feet] toward [toward], 5 feet at a step, each step
     * straight or diagonal toward it, from [start] to where it ends up, stopping before [toward] itself and as [pushed]
     * stops; null when it can't move at all.
     */
    fun pulled(toward: Square, start: Square, feet: Int, blocked: Set<Square>): List<Square>? {
        val path = mutableListOf(start)
        repeat(feet / SQUARE_FEET) {
            val at = path.last()
            val next = at.step((toward.x - at.x).sign, (toward.y - at.y).sign) ?: return path.takeIf { it.size > 1 }
            if (next == toward || next !in grid || next in walls.squares || next in blocked || walls.cutsCorner(at, next)) {
                return path.takeIf { it.size > 1 }
            }
            path += next
        }
        return path.takeIf { it.size > 1 }
    }
}

/** The four points where a square meets its neighbours. */
private fun corners(square: Square): List<Pair<Int, Int>> =
    (0..1).flatMap { dx -> (0..1).map { dy -> square.x + dx to square.y + dy } }

/**
 * Whether the segment from a to b passes through the inside of [square], not just along an edge or through a corner.
 * Clipped to the square's box, then its middle must be strictly inside.
 */
private fun crosses(ax: Double, ay: Double, bx: Double, by: Double, square: Square): Boolean {
    val dx = bx - ax
    val dy = by - ay
    var enter = 0.0
    var leave = 1.0
    val edges = listOf(-dx to ax - square.x, dx to square.x + 1 - ax, -dy to ay - square.y, dy to square.y + 1 - ay)
    for ((p, q) in edges) {
        if (p == 0.0) {
            if (q < 0) return false
            continue
        }
        val t = q / p
        if (p < 0) enter = maxOf(enter, t) else leave = minOf(leave, t)
    }
    if (leave - enter < EPSILON) return false
    val mx = ax + dx * (enter + leave) / 2
    val my = ay + dy * (enter + leave) / 2
    fun inside(value: Double, low: Int) = value > low + EPSILON && value < low + 1 - EPSILON
    return inside(mx, square.x) && inside(my, square.y)
}

private const val EPSILON = 1e-9
