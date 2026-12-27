package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// A stat block's save action that fills an area, as SRD 5.2.1 prints its breath weapons: "Dexterity Saving Throw: DC
// N, each creature in a 15-foot Cone. Failure: ... Success: Half damage."

/**
 * Every creature [monster]'s area save [action], printed at [place], catches aimed at [foe], the foe first and then
 * the rest in the Initiative order: the living with a square in the area ([areaAiming]), not one behind Total Cover
 * from where it spreads ([spreadsFrom]; a sphere from that square's corner south-east, as [unwalled] says), of either side, and not one a save it succeeded on spares from it
 * ([sparedFrom]). None where the monster or the foe stands nowhere, or the action fills no area.
 */
// shortcut: an area is aimed only at a foe the monster sees, pointed at it or centred on it, never at an empty square
// that would catch more (weaker), upgrade when a monster's aim weighs every square as a hero's does.
internal fun DndState.caughtAiming(monster: Actor, action: Monster.SaveAction, place: Int, foe: Actor): List<Actor> {
    val area = areaAiming(monster, action, foe) ?: return emptyList()
    val from = spreadsFrom(monster, action, foe) ?: return emptyList()
    val sphere = action.area is Monster.SaveAction.Area.Sphere
    val caught = everyoneIn().filter { creature ->
        checkNotNull(squareOf(creature)) in area && unwalled(monster, from, creature, sphere) && !creature.sparedFrom(monster, place)
    }
    return caught.sortedBy { it.id != foe.id }
}

/**
 * Where [monster]'s area save [action] lies aimed at [foe]: a cone or a line from the monster's square pointing at the
 * foe's, a sphere or a cube round the foe's square; null where either stands nowhere, or the action fills no area.
 */
internal fun DndState.areaAiming(monster: Actor, action: Monster.SaveAction, foe: Actor): Area? {
    val filled = action.area ?: return null
    val origin = squareOf(monster) ?: return null
    val aim = squareOf(foe) ?: return null
    return Area.aimedAt(filled.shape, if (filled.fromItself) origin else aim, aim)
}

/**
 * The square [monster]'s area save [action] aimed at [foe] spreads from, which cover is had against: the monster's for a
 * cone or a line, the foe's for a sphere (its corner south-east) or a cube; null where it stands nowhere, or the action fills no area.
 */
internal fun DndState.spreadsFrom(monster: Actor, action: Monster.SaveAction, foe: Actor): Square? {
    val filled = action.area ?: return null
    return squareOf(if (filled.fromItself) monster else foe)
}
