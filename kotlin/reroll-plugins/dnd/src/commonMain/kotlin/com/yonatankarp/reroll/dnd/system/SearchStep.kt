package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.fog.fogged
import com.yonatankarp.reroll.dnd.fog.partySight
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/**
 * Where a party member steps when it sees no foe but the fight goes on: along the shortest walk to the nearest square
 * the party doesn't see now, through difficult terrain and the ground a spell roughened, as far as it can go this turn. Null in a fight with no fog, for a monster, with no foe
 * standing, or with nowhere left to look.
 */
internal fun DndState.searchStep(actor: Actor, rulebook: Rulebook): Square? {
    val combat = combat ?: return null
    val here = combat.placement.positions[actor.id] ?: return null
    if (actor.side != Actor.Side.Party || !fogged) return null
    if (combat.order.map(actors::getValue).none { it.side != actor.side && !it.isDown }) return null
    val seen = partySight(rulebook).squares
    val walls = combat.terrain.walls.squares
    val nearest = ground.reachable(here, Int.MAX_VALUE, walls, emptySet(), squeeze = false, jump = null)
        .filter { it.square !in seen }
        .minByOrNull { it.feet } ?: return null
    val moves = actor.squaresToMove(this, rulebook).map { it.reach.square }.toSet()
    return nearest.path.reversed().firstOrNull { it in moves }
}
