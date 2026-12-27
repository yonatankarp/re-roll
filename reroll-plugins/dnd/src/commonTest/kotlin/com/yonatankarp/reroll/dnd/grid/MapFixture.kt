package com.yonatankarp.reroll.dnd.grid

import com.yonatankarp.reroll.dnd.grid.area.Area
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.kernel.actor.ActorId

// A test draws its map as one string per row and one character per square, and says which characters it means.

/** The squares drawn with any of [codes]: those of the first code first, each code's from the top row down. */
fun squaresOf(rows: List<String>, codes: String): List<Square> = codes.toList().flatMap { code ->
    rows.flatMapIndexed { y, row -> row.mapIndexedNotNull { x, cell -> if (cell == code) Square(x, y) else null } }
}

fun gridOf(rows: List<String>) = GridSize(rows.first().length, rows.size)

/** Walls on the squares drawn with any of [codes], with no corner opened unless the test opens some. */
fun wallsOf(rows: List<String>, codes: String, openCorners: Set<Walls.Corner> = emptySet()) =
    Walls(squaresOf(rows, codes).toSet(), openCorners)

/**
 * The ground drawn by [rows]: walls on the squares with any of the [walls] codes, difficult terrain on those with any
 * of [difficult], h half cover and t three-quarters cover.
 */
fun terrainOf(
    rows: List<String>,
    walls: String = "#",
    difficult: String = "~",
    openCorners: Set<Walls.Corner> = emptySet(),
) = Terrain(
    gridOf(rows), wallsOf(rows, walls, openCorners),
    difficult = squaresOf(rows, difficult).toSet(),
    half = squaresOf(rows, "h").toSet(),
    threeQuarters = squaresOf(rows, "t").toSet(),
)

/** The grid drawn as one string per row, each square as the character [code] gives it. */
fun drawn(grid: GridSize, code: (Square) -> Char): List<String> =
    (0 until grid.height).map { y -> (0 until grid.width).joinToString("") { x -> code(Square(x, y)).toString() } }

/** The [field] with # on each square the area covers and @ on its [caster] where the area leaves the caster out. */
fun Area.drawnOn(field: GridSize, caster: Square): List<String> = drawn(field) { square ->
    when {
        square in this -> '#'
        square == caster -> '@'
        else -> '.'
    }
}

/** Cover as a map draws it: 0 none, 2 half, 5 three-quarters, T total. */
fun Cover.code(): Char = when (this) {
    Cover.None -> '0'
    Cover.Half -> '2'
    Cover.ThreeQuarters -> '5'
    Cover.Total -> 'T'
}

/** A reach as "square/feet/path", the path's squares joined by >. */
fun Terrain.Reach.text(): String = "${square.x},${square.y}/$feet/" + path.joinToString(">") { "${it.x},${it.y}" }

/**
 * The map drawn by [rows], where 1 to 9 are the party's start squares in order and a to i the monsters'. A test of
 * something else fails here when the map is refused.
 */
fun battlemapOf(rows: List<String>): Battlemap = battlemapOf(
    rows.map { row -> row.map { if (it.isLetterOrDigit() && it !in "htdx") '.' else it }.joinToString("") },
    squaresOf(rows, "123456789"),
    squaresOf(rows, "abcdefghi"),
)

/**
 * The squares a map drawn by [rows] marks: # walls, ~ difficult terrain, h half cover, t three-quarters cover, d Dim
 * Light and x Darkness; anything else is open ground.
 */
fun marksOf(rows: List<String>) = Battlemap.Marks(
    walls = squaresOf(rows, "#").toSet(), difficult = squaresOf(rows, "~").toSet(), half = squaresOf(rows, "h").toSet(),
    threeQuarters = squaresOf(rows, "t").toSet(), dim = squaresOf(rows, "d").toSet(), dark = squaresOf(rows, "x").toSet(),
)

fun battlemapOf(
    codes: List<String>,
    party: List<Square>,
    monsters: List<Square>,
    picture: Picture? = null,
    objects: List<MapObject> = emptyList(),
): Battlemap =
    when (val result = Battlemap.of(codes.first().length, codes.size, marksOf(codes), party, monsters, picture, objects)) {
        is Battlemap.Result.Built -> result.battlemap
        is Battlemap.Result.Refused -> error("The test's map is refused: ${result.findings}")
    }

/** The map built; a test of something else fails here when the map is refused. */
fun Battlemap.Result.built(): Battlemap = when (this) {
    is Battlemap.Result.Built -> battlemap
    is Battlemap.Result.Refused -> error("The test's map is refused: $findings")
}

/** What was found wrong with a map as written: nothing when it was built. */
fun Battlemap.Result.findings(): List<Battlemap.Finding> = when (this) {
    is Battlemap.Result.Built -> emptyList()
    is Battlemap.Result.Refused -> findings
}

/** So many creatures, named [prefix]1, [prefix]2 and so on. */
fun actors(prefix: String, count: Int): List<ActorId> = List(count) { ActorId("$prefix${it + 1}") }

/** Where creatures stand, by their ids' text. */
fun Map<ActorId, Square>.byName(): Map<String, Square> = mapKeys { (id, _) -> id.value }

/** The roadside map of the shipped goblin-ambush adventure: # pines, ~ brambles, h cover (open ground to a walker). */

/** The picture the road's maps are cropped from: 1600 by 1100 pixels, the whole of it, in squares of 100 pixels. */
val ROAD_PICTURE = Picture.of("assets/road-map.webp", Picture.Crop(0, 0, 1600, 1100), 16, 11)

val ROAD = listOf(
    "####..####...###",
    "##..h...##..h.##",
    "#.......~~......",
    ".h...........h..",
    "................",
    "......hh........",
    "................",
    "..h........~~...",
    "#.....h.......##",
    "##..~~...h...###",
    "####...####..###",
)

/** The road with the shipped roadside fight's start squares: 1 to 4 the party's, a to c the goblins'. */
val ROADSIDE = ROAD
    .marked('1', Square(2, 4)).marked('2', Square(2, 5)).marked('3', Square(2, 6)).marked('4', Square(3, 5))
    .marked('a', Square(9, 4)).marked('b', Square(9, 6)).marked('c', Square(10, 5))

/** [rows] with [code] drawn over the squares at [marks]. */
fun List<String>.marked(code: Char, vararg marks: Square): List<String> = mapIndexed { y, row ->
    row.mapIndexed { x, cell -> if (Square(x, y) in marks) code else cell }.joinToString("")
}

/** The start squares drawn 1 to 9 on a map, in that order. */
fun startsOn(rows: List<String>): List<Square> = squaresOf(rows, "123456789")

/** The squares of a drawn map that nobody can be placed on: # a wall and o a creature placed before. */
fun takenOn(rows: List<String>): Set<Square> = squaresOf(rows, "#o").toSet()

/**
 * The cover every square of a drawn map has from the attacker on @ (or on W, an attacker standing in a wall), with a
 * creature on each c: 0 none, 2 half, 5 three-quarters, T total.
 */
fun coverOn(rows: List<String>, openCorners: Set<Walls.Corner> = emptySet()): List<String> {
    val terrain = terrainOf(rows, walls = "#W", openCorners = openCorners)
    val attacker = squaresOf(rows, "@W").single()
    val creatures = squaresOf(rows, "c").toSet()
    return drawn(gridOf(rows)) { square -> terrain.cover(attacker, square, creatures).code() }
}

/** Every square's cover from [from] with no creature in the way: 0 none, 2 half, 5 three-quarters, T total. */
fun Terrain.coverFrom(from: Square): List<String> =
    drawn(grid) { square -> cover(from, square, emptySet()).code() }

/**
 * The [written] map with @ on a walker at [start] and, on each square it can end a move of [feet] on, the 5-foot
 * steps spent to get there: 1 for 5 feet. The walker can't enter the squares written #.
 */
fun Terrain.walkedFrom(start: Square, feet: Int, written: List<String>): List<String> {
    val walls = squaresOf(written, "#").toSet()
    val steps = reachable(start, feet, blocked = walls, occupied = emptySet(), squeeze = false, jump = null)
        .associate { it.square to (it.feet / 5).digitToChar() }
    return drawn(grid) { square -> if (square == start) '@' else steps[square] ?: written[square.y][square.x] }
}
