package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

// A wall across row 3 of a 30 by 30 map with a door in it on 5,3, the fighter on its turn beside it on 5,4 and a goblin
// beyond it on 5,1.

val THE_DOOR = MapObject.Id("door")

/** Where the door stands. */
val THE_DOORWAY = Square(5, 3)

/** A wooden door, Armor Class 15 and 18 Hit Points, standing [as], forced at [forceDc] (none unless the test says). */
fun aDoor(standing: MapObject.Door, forceDc: Int? = null) = MapObject(
    THE_DOOR, setOf(THE_DOORWAY), 15, 18, emptySet(), emptySet(), emptySet(), null, true,
    door = standing, forceDc = forceDc?.let(Dc::of),
)

/** The wall across row 3, with the doorway walled too unless the door stands [open]. */
fun theWallWithADoor(open: Boolean): Terrain {
    val wall = (0 until 30).map { Square(it, 3) }.filterNot { open && it == THE_DOORWAY }
    return Terrain(GridSize(30, 30), Walls(wall.toSet(), emptySet()), emptySet(), emptySet(), emptySet())
}

/**
 * The fighter on [at] (5,4 unless the test says) beside the door standing as [door] has it, at [hp] Hit Points left
 * (whole unless the test says), the goblin beyond it on 5,1, and [others] about.
 */
fun theFighterAtTheDoor(
    door: MapObject,
    at: Square = Square(5, 4),
    hp: Int = door.maxHp,
    fighter: Actor = thePlayer(SRD_FIGHTER),
    vararg others: Pair<Actor, Square>,
): DndState = anArenaWith(
    listOf(Combat.Thing(door, hp)), fighter to at, aGoblin() to Square(5, 1), *others,
    terrain = theWallWithADoor(open = door.door == MapObject.Door.Open),
)

/** The options of the turn going on that do something with a door, as [ARENA_RULES] offer them. */
fun DndState.doorsOffered(): List<Option> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.filter { it.id.value.startsWith("door:") }

/** The option to do [how] with the door. */
fun doorOption(how: TurnChoice.Door.How): Option = TurnChoice.Door(THE_DOOR, how).option

/** The player doing [how] with the door, on d20s showing [faces]. */
fun DndState.doorUsed(how: TurnChoice.Door.How, vararg faces: Int): Played =
    played(DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Door(THE_DOOR, how)), *faces)
