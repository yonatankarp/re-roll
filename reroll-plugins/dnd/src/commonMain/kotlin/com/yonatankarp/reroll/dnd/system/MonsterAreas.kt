package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// A stat block's save action that fills an area, as SRD 5.2.1 prints its breath weapons: "Dexterity Saving Throw: DC
// N, each creature in a 15-foot Cone. Failure: ... Success: Half damage."

/** Where a stat block's area save is aimed: at the creature [at], with those it has [caught] there, in the order they save. */
internal class AimedArea(val at: Actor, caught: List<Actor>) {
    val caught: List<Actor> = caught.toList()
}

/**
 * Where [monster] aims its area save [action], printed at [place], to catch [foe]: of [foe] itself and every other foe
 * it may aim at ([aimedAt]), the one whose aim still catches [foe] with the fewest of the monster's own side in it,
 * itself included, then with the most foes, [foe] itself before one no better. Never an aim that catches a creature that
 * has the monster Charmed, which the Charmed can't target. Null where no aim is left.
 */
// shortcut: an area is aimed only at a foe the monster sees, pointed at it or centred on it, never at an empty square
// that would catch more (weaker), upgrade when a monster's aim weighs every square as a hero's does.
internal fun DndState.aimedToCatch(monster: Actor, action: Monster.SaveAction, place: Int, foe: Actor, rulebook: Rulebook): AimedArea? {
    val aims = listOf(foe) + aimedAt(monster, action, rulebook).filter { it.id != foe.id }
    return aims.map { at -> AimedArea(at, caughtAiming(monster, action, place, at, rulebook).sortedBy { it.id != foe.id }) }
        .filter { aimed -> aimed.caught.any { it.id == foe.id } && aimed.caught.none(monster::charmedBy) }
        .minWithOrNull(
            compareBy<AimedArea> { aimed -> aimed.caught.count { it.side == monster.side } }
                .thenByDescending { aimed -> aimed.caught.count { it.side != monster.side } },
        )
}

/**
 * The foes [monster] may aim its area save [action] at besides the one it means to catch, in the Initiative order: those
 * it may harm ([foesOf]) within the action's feet that it sees, not behind Total Cover. None for an emanation, which
 * lies round the monster wherever it is aimed.
 */
private fun DndState.aimedAt(monster: Actor, action: Monster.SaveAction, rulebook: Rulebook): List<Actor> = when (action.area) {
    is Monster.SaveAction.Area.Emanation, null -> emptyList()
    is Monster.SaveAction.Area.Cone, is Monster.SaveAction.Area.Line, is Monster.SaveAction.Area.Sphere, is Monster.SaveAction.Area.Cube ->
        foesOf(monster, rulebook).filter { foe ->
            feetBetween(monster, foe) <= action.feet && coverAgainst(monster, foe) != Cover.Total && seesCreature(monster, foe, rulebook)
        }
}

/**
 * Every creature [monster]'s area save [action], printed at [place], catches aimed at [foe], in the Initiative order:
 * the living with a square in the area ([areaAiming]), not one behind Total Cover from where it spreads
 * ([spreadsFrom], from the one of the area's [Area.pointsOfOrigin] that catches the best for the monster,
 * [fromTheBest], or for an emanation from anywhere on the monster's square), of either side, and not one a save it
 * succeeded on spares from it ([sparedFrom]). An emanation leaves out the monster it spreads from, and where its
 * stat block says so, every creature that does not see the monster. None where the monster or the foe stands nowhere,
 * or the action fills no area.
 */
// shortcut: an emanation spreads from the monster's one square, whatever its size (weaker: a Large or bigger one's
// reaches farther as printed), upgrade when a creature fills the space of its size (B1).
// shortcut: an emanation printed for "each enemy" catches the monster's own side too (weaker), as the data writes it
// and "each creature" alike, upgrade when the data tells them apart.
// shortcut: demons save against a vrock's Stunning Screech, though printed to succeed on their own (weaker for the
// vrock, whose side alone has demons), upgrade when the data writes whom a save spares.
// shortcut: a sphinx of valor roars once a day with its First Roar, though printed to roar three times, the Second and
// the Third worse (weaker), as the data writes the First alone, upgrade when it writes the other two.
// shortcut: an emanation takes the whole action, though a doppelganger's Unsettling Visage and a sphinx of valor's Roar
// are printed as a part of their Multiattack beside its strikes (weaker), upgrade when a Multiattack plays as the
// routine it prints (#337).
internal fun DndState.caughtAiming(monster: Actor, action: Monster.SaveAction, place: Int, foe: Actor, rulebook: Rulebook): List<Actor> {
    val area = areaAiming(monster, action, foe) ?: return emptyList()
    val from = spreadsFrom(monster, action, foe) ?: return emptyList()
    fun caughtFrom(point: Pair<Double, Double>?) = everyoneIn().filter { creature ->
        checkNotNull(squareOf(creature)) in area && unwalled(monster, from, creature, point) && !creature.sparedFrom(monster, place)
    }
    return when (val filled = action.area) {
        is Monster.SaveAction.Area.Emanation ->
            caughtFrom(point = null).filter { it.id != monster.id && (!filled.seeing || seesCreature(it, monster, rulebook)) }
        is Monster.SaveAction.Area.Cone, is Monster.SaveAction.Area.Line, is Monster.SaveAction.Area.Sphere, is Monster.SaveAction.Area.Cube, null ->
            fromTheBest(monster, area.pointsOfOrigin, { true }, ::caughtFrom)
    }
}

/**
 * Where [monster]'s area save [action] lies aimed at [foe]: a cone or a line from the monster's square pointing at the
 * foe's, an emanation round the monster's, a sphere or a cube round the foe's square, from the monster's; null where
 * either stands nowhere, or the action fills no area.
 */
internal fun DndState.areaAiming(monster: Actor, action: Monster.SaveAction, foe: Actor): Area? {
    val filled = action.area ?: return null
    val origin = squareOf(monster) ?: return null
    val aim = squareOf(foe) ?: return null
    // A sphere or a cube lies round the aim whatever its origin, which only says where a cube spreads from.
    return Area.aimedAt(filled.shape, origin, aim)
}

/**
 * The square lines from [monster]'s area save [action] aimed at [foe] are reckoned beside, with the walls between it,
 * the area's point of origin and a creature looked at: the monster's for a cone, a line or an emanation, the foe's for
 * a sphere or a cube; null where it stands nowhere, or the action fills no area.
 */
internal fun DndState.spreadsFrom(monster: Actor, action: Monster.SaveAction, foe: Actor): Square? {
    val filled = action.area ?: return null
    return squareOf(if (filled.fromItself) monster else foe)
}
