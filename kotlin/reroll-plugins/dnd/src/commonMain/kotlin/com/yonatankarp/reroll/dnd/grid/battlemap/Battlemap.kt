package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.STEPS
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.LightSource
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * A fight's map: the ground, the squares each side starts on, the [picture] it is cropped from, which the fog of war
 * counts the party's sight on (null: a map with no picture, fought with nothing hidden), and the [lights] fixed on it,
 * which light its ground as the fight starts. Built only by [Battlemap.of].
 */
class Battlemap private constructor(
    val terrain: Terrain,
    private val partyStarts: List<Square>,
    internal val monsterStarts: List<Square>,
    val picture: Picture?,
    lights: List<LightSource>,
) {
    val lights: List<LightSource> = lights.toList()

    enum class Side { Party, Monsters }

    /**
     * The squares a map marks: its [walls], [difficult] terrain, [half] and [threeQuarters] cover, and the squares of
     * [dim] light and of [dark]ness, and of [shallow] and [deep] water. Every other square is open ground in bright
     * light.
     */
    class Marks(
        walls: Set<Square>,
        difficult: Set<Square>,
        half: Set<Square>,
        threeQuarters: Set<Square>,
        dim: Set<Square>,
        dark: Set<Square>,
        shallow: Set<Square> = emptySet(),
        deep: Set<Square> = emptySet(),
    ) {
        val walls: Set<Square> = walls.toSet()
        val difficult: Set<Square> = difficult.toSet()
        val half: Set<Square> = half.toSet()
        val threeQuarters: Set<Square> = threeQuarters.toSet()
        val dim: Set<Square> = dim.toSet()
        val dark: Set<Square> = dark.toSet()
        val shallow: Set<Square> = shallow.toSet()
        val deep: Set<Square> = deep.toSet()
    }

    /** Something wrong with a map as it was written. */
    sealed interface Finding {
        /** A map is 2 to 60 squares across. */
        data class ColumnsOutOfRange(val columns: Int) : Finding

        /** A map is 2 to 60 squares down. */
        data class RowsOutOfRange(val rows: Int) : Finding

        data class NoStarts(val side: Side) : Finding

        /** A start square that is off the map or in a wall. */
        data class StartNotOpen(val side: Side, val square: Square) : Finding

        /** The party can't walk from its first start square to beside any monster's. */
        data object MonstersOutOfReach : Finding

        /** The light fixed at [light] in the map's list of them, counted from 0, stands off the map. */
        data class LightOffTheMap(val light: Int) : Finding
    }

    sealed interface Result {
        class Built internal constructor(val battlemap: Battlemap) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    /** The party on its start squares, then the monsters on theirs, each on what the walls and the others leave. */
    fun place(party: List<ActorId>, monsters: List<ActorId>): Placement {
        val walls = terrain.walls.squares
        val placed = Placement.onMap(terrain.grid, party, partyStarts, walls)
        val others = Placement.onMap(terrain.grid, monsters, monsterStarts, walls + placed.values)
        return Placement(terrain.grid, placed + others)
    }

    companion object {
        /**
         * The map [columns] by [rows] squares with the squares it [marks], the party's starts and the monsters', cropped
         * from [picture] if it has one. Gives the map, or everything wrong with it, in the order it is checked. Whether
         * the party can walk to the monsters is asked only of a map 2 to 60 squares each way. A square marked off the map
         * is no part of it.
         */
        fun of(
            columns: Int,
            rows: Int,
            marks: Marks,
            party: List<Square>,
            monsters: List<Square>,
            picture: Picture? = null,
            lights: List<LightSource> = emptyList(),
        ): Result {
            fun open(square: Square) = square.x < columns && square.y < rows && square !in marks.walls
            val findings = buildList {
                if (columns !in SIZES) add(Finding.ColumnsOutOfRange(columns))
                if (rows !in SIZES) add(Finding.RowsOutOfRange(rows))
                if (party.isEmpty()) add(Finding.NoStarts(Side.Party))
                if (monsters.isEmpty()) add(Finding.NoStarts(Side.Monsters))
                party.filterNot(::open).forEach { add(Finding.StartNotOpen(Side.Party, it)) }
                monsters.filterNot(::open).forEach { add(Finding.StartNotOpen(Side.Monsters, it)) }
                // A map of the wrong size is not walked: one far too big would be walked for ever.
                val first = party.firstOrNull().takeIf { columns in SIZES && rows in SIZES }
                if (first != null && open(first) && !besideAny(walkable(first, ::open), monsters)) {
                    add(Finding.MonstersOutOfReach)
                }
                lights.withIndex().filterNot { (_, light) -> light.at.x < columns && light.at.y < rows }
                    .forEach { add(Finding.LightOffTheMap(it.index)) }
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            val grid = GridSize(columns, rows)
            fun onTheMap(marked: Set<Square>) = marked.filterTo(mutableSetOf()) { it in grid }
            val terrain = Terrain(
                grid, Walls(onTheMap(marks.walls), emptySet()),
                difficult = onTheMap(marks.difficult), half = onTheMap(marks.half),
                threeQuarters = onTheMap(marks.threeQuarters), dim = onTheMap(marks.dim), dark = onTheMap(marks.dark),
                shallow = onTheMap(marks.shallow), deep = onTheMap(marks.deep),
            )
            return Result.Built(Battlemap(terrain, party.toList(), monsters.toList(), picture, lights))
        }
    }
}

private val SIZES = 2..60

/** Every square that can be walked to from [first] through open squares, corners and all. */
private fun walkable(first: Square, open: (Square) -> Boolean): Set<Square> {
    val reached = mutableSetOf(first)
    val queue = ArrayDeque(listOf(first))
    while (queue.isNotEmpty()) {
        val next = queue.removeFirst()
        for ((dx, dy) in STEPS) {
            val square = next.step(dx, dy) ?: continue
            if (open(square) && reached.add(square)) queue += square
        }
    }
    return reached
}

private fun besideAny(reached: Set<Square>, monsters: List<Square>): Boolean =
    monsters.any { monster -> STEPS.any { (dx, dy) -> monster.step(dx, dy) in reached } }
