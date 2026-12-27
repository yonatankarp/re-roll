package com.yonatankarp.reroll.dnd.grid

import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls

/**
 * A creature's move over a drawn map: @ is the mover, # a wall, ~ difficult terrain, w shallow water, W deep water and o
 * another creature, which the mover can pass but not end on. Its answers are drawn over the same map.
 */
class Move(
    private val rows: List<String>,
    private val feet: Int,
    private val squeeze: Boolean,
    private val openCorners: Set<Walls.Corner>,
    private val from: Square,
    private val entersWalls: Boolean,
    private val alsoBlocked: Set<Square>,
    private val alsoDifficult: Set<Square>,
    private val swim: Int?,
) {
    private fun reaches(): List<Terrain.Reach> {
        val walls = squaresOf(rows, "#").toSet()
        val terrain = Terrain(
            gridOf(rows), Walls(walls, openCorners),
            difficult = squaresOf(rows, "~").toSet() + alsoDifficult, half = emptySet(), threeQuarters = emptySet(),
            shallow = squaresOf(rows, "w").toSet(), deep = squaresOf(rows, "W").toSet(),
        )
        val blocked = (if (entersWalls) emptySet() else walls) + alsoBlocked
        val occupied = squaresOf(rows, "o").toSet()
        return terrain.reachable(from, feet, blocked, occupied, squeeze = squeeze, jump = null, swim = swim)
    }

    /** The map with, on each square the mover can end on, the 5-foot steps spent to get there: 1 for 5 feet. */
    fun spent(): List<String> {
        val steps = reaches().associate { it.square to (it.feet / 5).digitToChar() }
        return drawn(gridOf(rows)) { square -> steps[square] ?: rows[square.y][square.x] }
    }

    /** The map with a on the square found first, b on the next, and so on. */
    fun found(): List<String> {
        val order = reaches().mapIndexed { index, reach -> reach.square to ORDER[index] }.toMap()
        return drawn(gridOf(rows)) { square -> order[square] ?: rows[square.y][square.x] }
    }

    /** The map with 1 on the first square walked through on the way to [square], 2 on the next, up to [square]. */
    fun pathTo(square: Square): List<String> {
        val path = reaches().single { it.square == square }.path
        val steps = path.mapIndexed { index, step -> step to (index + 1).digitToChar() }.toMap()
        return drawn(gridOf(rows)) { at -> steps[at] ?: rows[at.y][at.x] }
    }
}

private const val ORDER = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

/**
 * A move of [feet] by the creature drawn @, or one standing at [from] off the map. It can't enter walls unless it
 * [entersWalls], nor the squares in [alsoBlocked]; [alsoDifficult] are difficult squares drawn as something else. With
 * a Swim Speed it may [swim] that many feet in all.
 */
fun aMoveOn(
    rows: List<String>,
    feet: Int,
    squeeze: Boolean = false,
    openCorners: Set<Walls.Corner> = emptySet(),
    from: Square = squaresOf(rows, "@").single(),
    entersWalls: Boolean = false,
    alsoBlocked: Set<Square> = emptySet(),
    alsoDifficult: Set<Square> = emptySet(),
    swim: Int? = null,
) = Move(rows, feet, squeeze, openCorners, from, entersWalls, alsoBlocked, alsoDifficult, swim)
