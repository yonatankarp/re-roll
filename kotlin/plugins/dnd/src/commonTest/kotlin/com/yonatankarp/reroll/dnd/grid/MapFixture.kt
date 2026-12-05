package com.yonatankarp.reroll.dnd.grid

import com.yonatankarp.reroll.kernel.system.ActorId

// A test draws its map as one string per row and one character per square, and says which characters it means.

/** The squares drawn with any of [codes]: those of the first code first, each code's from the top row down. */
fun squaresOf(rows: List<String>, codes: String): List<Square> = codes.toList().flatMap { code ->
    rows.flatMapIndexed { y, row -> row.mapIndexedNotNull { x, cell -> if (cell == code) Square(x, y) else null } }
}

fun gridOf(rows: List<String>) = GridSize(rows.first().length, rows.size)

/** Walls on the squares drawn with any of [codes], with no corner opened unless the test opens some. */
fun wallsOf(rows: List<String>, codes: String, openCorners: Set<Walls.Corner> = emptySet()) =
    Walls(squaresOf(rows, codes).toSet(), openCorners)

/** So many creatures, named [prefix]1, [prefix]2 and so on. */
fun actors(prefix: String, count: Int): List<ActorId> = List(count) { ActorId("$prefix${it + 1}") }

/** Where creatures stand, by their ids' text. */
fun Map<ActorId, Square>.byName(): Map<String, Square> = mapKeys { (id, _) -> id.value }

/** The roadside map of the shipped goblin-ambush adventure: # pines, ~ brambles, h cover (open ground to a walker). */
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

/** [rows] with [code] drawn over the squares at [marks]. */
fun List<String>.marked(code: Char, vararg marks: Square): List<String> = mapIndexed { y, row ->
    row.mapIndexed { x, cell -> if (Square(x, y) in marks) code else cell }.joinToString("")
}
