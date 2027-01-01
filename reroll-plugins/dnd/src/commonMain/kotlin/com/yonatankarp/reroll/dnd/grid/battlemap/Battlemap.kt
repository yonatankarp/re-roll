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
 * counts the party's sight on (null: a map with no picture, fought with nothing hidden), the [objects] on it that can be
 * broken, those that fill their squares walls in its [terrain], and the [lights] fixed on it, which light its ground as
 * the fight starts. Built only by [Battlemap.of].
 */
class Battlemap private constructor(
    val terrain: Terrain,
    private val partyStarts: List<Square>,
    internal val monsterStarts: List<Square>,
    val picture: Picture?,
    objects: List<MapObject>,
    lights: List<LightSource>,
) {
    val objects: List<MapObject> = objects.toList()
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

        /** Two objects on the map go by [id]. */
        data class ObjectIdTwice(val id: MapObject.Id) : Finding

        /** The object [id] stands on [square], off the map or in a wall. */
        data class ObjectNotOpen(val id: MapObject.Id, val square: Square) : Finding

        /** The object [id] stands on squares that no 2 by 2 block holds: it is bigger than Large. */
        data class ObjectTooBig(val id: MapObject.Id) : Finding

        /** The object [id] stands on a square an object listed before it stands on. */
        data class ObjectsOverlap(val id: MapObject.Id) : Finding

        /** The object [id] fills [square], which a side starts on. */
        data class ObjectOnStart(val id: MapObject.Id, val square: Square) : Finding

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
         * the party can walk to the monsters is asked only of a map 2 to 60 squares each way, as if every object were
         * broken. A square marked off the map is no part of it. Each of the [objects] stands on open squares of the
         * map inside one 2 by 2 block, on no square of another, a filled one on no start square, and goes by its own
         * id; the squares it fills are walls, but for a door that starts open. Each of the [lights] stands on the map.
         */
        fun of(
            columns: Int,
            rows: Int,
            marks: Marks,
            party: List<Square>,
            monsters: List<Square>,
            picture: Picture? = null,
            objects: List<MapObject> = emptyList(),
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
                addAll(objectFindings(objects, ::open, (party + monsters).toSet()))
                lights.withIndex().filterNot { (_, light) -> light.at.x < columns && light.at.y < rows }
                    .forEach { add(Finding.LightOffTheMap(it.index)) }
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            val grid = GridSize(columns, rows)
            fun onTheMap(marked: Set<Square>) = marked.filterTo(mutableSetOf()) { it in grid }
            val filled = objects.filter { it.fills && it.door != MapObject.Door.Open }.flatMap { it.at }
            val terrain = Terrain(
                grid, Walls(onTheMap(marks.walls) + filled, emptySet()),
                difficult = onTheMap(marks.difficult), half = onTheMap(marks.half),
                threeQuarters = onTheMap(marks.threeQuarters), dim = onTheMap(marks.dim), dark = onTheMap(marks.dark),
                shallow = onTheMap(marks.shallow), deep = onTheMap(marks.deep),
            )
            return Result.Built(Battlemap(terrain, party.toList(), monsters.toList(), picture, objects, lights))
        }
    }
}

private val SIZES = 2..60

// What is wrong with how [objects] stand on the map, object by object in the order listed.
private fun objectFindings(objects: List<MapObject>, open: (Square) -> Boolean, starts: Set<Square>): List<Battlemap.Finding> {
    val ids = mutableSetOf<MapObject.Id>()
    val stood = mutableSetOf<Square>()
    return objects.flatMap { each ->
        buildList {
            if (!ids.add(each.id)) add(Battlemap.Finding.ObjectIdTwice(each.id))
            each.at.filterNot(open).forEach { add(Battlemap.Finding.ObjectNotOpen(each.id, it)) }
            val across = each.at.maxOf { it.x } - each.at.minOf { it.x }
            val down = each.at.maxOf { it.y } - each.at.minOf { it.y }
            if (across > 1 || down > 1) add(Battlemap.Finding.ObjectTooBig(each.id))
            if (each.at.any { it in stood }) add(Battlemap.Finding.ObjectsOverlap(each.id))
            if (each.fills) each.at.filter { it in starts }.forEach { add(Battlemap.Finding.ObjectOnStart(each.id, it)) }
            stood += each.at
        }
    }
}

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
