package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/** What an encounter fights: its monsters, its loot, and the map it is fought on, as it plays. */
data class EncounterSeen(
    val id: Encounter.Id,
    val fielded: List<DndEncounter.Fielded>,
    val loot: DndEncounter.Loot?,
    val map: MapSeen?,
)

/** A map as it plays: its ground, its picture, and where so many of the party and of the monsters start on it. */
data class MapSeen(
    val grid: GridSize,
    val walls: Walls,
    val difficult: Set<Square>,
    val half: Set<Square>,
    val threeQuarters: Set<Square>,
    val dim: Set<Square>,
    val dark: Set<Square>,
    val picture: Picture?,
    val starts: Map<ActorId, Square>,
)

fun DndEncounter.seen(): EncounterSeen =
    EncounterSeen(id, fielded, loot, battlemap?.seen(party = PARTY, monsters = fielded.sumOf { it.count }))

fun Battlemap.seen(party: Int, monsters: Int): MapSeen = MapSeen(
    terrain.grid, terrain.walls, terrain.difficult, terrain.half, terrain.threeQuarters, terrain.dim, terrain.dark, picture,
    place((1..party).map { ActorId("party-$it") }, (1..monsters).map { ActorId("monster-$it") }).positions,
)

// A party of four, as the shipped maps start.
private const val PARTY = 4
