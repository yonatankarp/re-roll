package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.fog.partySight
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.squaresOf
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence

// Fights in the fog of war: a room of 12 by 7 squares with a wall down column 6 and a door in it on row 3, cropped
// from a picture in squares of 100 pixels, and what the party sees of the road at the shipped fights' start.

/** The room: a wall down column 6 but for its door on row 3. */
val THE_ROOM = listOf(
    "......#.....",
    "......#.....",
    "......#.....",
    "............",
    "......#.....",
    "......#.....",
    "......#.....",
)

/** The room with Dim Light on the first three squares of row 0 and Darkness on rows 5 and 6. */
val THE_DARK_ROOM = listOf(
    "ddd...#.....",
    "......#.....",
    "......#.....",
    "............",
    "......#.....",
    "xxxxxx#xxxxx",
    "xxxxxx#xxxxx",
)

/** The picture the room is drawn on, the whole of it, in squares of 100 pixels. */
val THE_ROOMS_PICTURE = Picture.of("test.webp", Picture.Crop(0, 0, 1200, 700), 12, 7)

/** The room cropped from 2 squares right and 1 down on a larger picture. */
val THE_ROOM_CROPPED = Picture.of("test.webp", Picture.Crop(200, 100, 1200, 700), 12, 7)

/** The cells of the room's picture, as [rows] of o (seen) and - (not). */
fun seenOn(vararg rows: String): Set<Square> = squaresOf(rows.toList(), "o").toSet()

/**
 * A fight in [rows] (the room unless the test draws another) on its picture, so in fog, between the creatures
 * [standing], each on its square, the first one's turn.
 */
fun aFoggedFight(
    vararg standing: Pair<Actor, Square>,
    rows: List<String> = THE_ROOM,
    picture: Picture = THE_ROOMS_PICTURE,
    revealed: Set<Square> = emptySet(),
): DndState {
    val walled = terrainOf(rows)
    val terrain = Terrain(
        walled.grid, walled.walls, squaresOf(rows, "~").toSet(), squaresOf(rows, "h").toSet(),
        squaresOf(rows, "t").toSet(), dim = squaresOf(rows, "d").toSet(), dark = squaresOf(rows, "x").toSet(),
    )
    val combat = Combat(
        A_FIGHT, standing.map { it.first.id }, 0, 1,
        placed(terrain.grid.width, terrain.grid.height, *standing.map { (it, at) -> it.id to at }.toTypedArray()),
        terrain, NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(), picture,
    )
    val seen = if (revealed.isEmpty()) emptyMap() else mapOf(picture.id to revealed)
    return DndState(standing.map { it.first }, combat = combat, revealed = seen)
}

/** The fighter on 1,4 in the light of the dark room, a goblin beside it in the darkness, another seen on 4,1. */
fun aGoblinInTheDarkBesideTheFighter(): DndState = aFoggedFight(
    thePlayer(SRD_FIGHTER) to Square(1, 4), aGoblin() to Square(1, 5), aGoblin(GOBLIN_2) to Square(4, 1),
    rows = THE_DARK_ROOM,
)

/** The same fight with no fog: its map has no picture. */
fun DndState.unfogged(): DndState {
    val combat = checkNotNull(combat)
    return DndState(
        actors.values.toList(), gold, difficulty,
        Combat(
            combat.encounter, combat.order, combat.index, combat.round, combat.placement, combat.terrain,
            combat.options, combat.loot, combat.calmRounds, emptyMap(), combat.partyShare, combat.dropped,
        ),
    )
}

/** The foes the party sees in this fight, by id, in the order of the run's creatures. */
fun DndState.foesSeen(): Set<ActorId> = partySight(SRD_RULEBOOK).foes

/** The squares the party sees in this fight. */
fun DndState.squaresSeen(): Set<Square> = partySight(SRD_RULEBOOK).squares

/** The road seen from the party's first start on its west side, at the roadside fight's start. */
val THE_ROAD_SEEN_FROM_ITS_WEST = seenOn(
    "-oooooooo---ooo-",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "ooooooooooooooo-",
    "-ooooooooooooo--",
)

/** The road seen from the party's first start further down it, at the rearguard fight's start. */
val THE_ROAD_SEEN_FROM_FURTHER_DOWN = seenOn(
    "-oooooooo--oooo-",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "oooooooooooooooo",
    "ooooooooooooooo-",
    "-ooooooooooooo--",
)

/**
 * What the fog adds once [actor] walks to [to] in this fight: the squares the party sees for the first time, and the
 * share of damage lowered, if either.
 */
fun DndState.revealedWalking(actor: ActorId, to: Square): List<DndEvent> {
    val moving = THE_RULES.runFrame(DndFrame.Move(actor, to), this, noDice())
    val finish = moving.next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame }
        .filterIsInstance<DndFrame.FinishMove>().single()
    return THE_RULES.runFrame(finish, after(moving.events), noDice()).events.fogs()
}

/** The fog's events among [this]: the squares seen and the share lowered. */
fun List<Occurrence<DndEvent>>.fogs(): List<DndEvent> = filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
    .filter { it is DndEvent.SquaresSeen || it is DndEvent.DamageShareLowered }

/** The squares of the room's picture seen for the first time, as an event. */
fun theRoomSeen(cells: Set<Square>, picture: Picture = THE_ROOMS_PICTURE): DndEvent = DndEvent.SquaresSeen(picture.id, cells)
