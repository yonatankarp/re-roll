package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

// The ground a fight is walked on: the map's, with the Difficult Terrain spells make of it.

/**
 * The ground of the fight as a creature walks it: the map's terrain, with each square a spell has roughened ([roughened])
 * difficult terrain too.
 */
internal val DndState.ground: Terrain
    get() {
        val terrain = checkNotNull(combat) { "No fight is on" }.terrain
        val rough = roughened
        return if (rough.isEmpty()) terrain else terrain.withDifficult(rough)
    }

/** The squares a spell's rough ground covers, left on any creature in the run while it lasts. */
internal val DndState.roughened: Set<Square>
    get() = actors.values.flatMap { it.effects }.mapNotNull { it.modifier as? Modifier.RoughGround }
        .flatMapTo(mutableSetOf()) { cubeSquares(it.side, it.at) }
