package com.yonatankarp.reroll.dnd.sight

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

// The light and darkness spells shed in a fight, over the light of its ground.

/** A spell's [lit] light or darkness that [effect] on [bearer] sheds, from [from]. */
internal class Shed(val bearer: Actor, val effect: ActiveEffect, val lit: Modifier.Lit, val from: Square) {
    /** Whether it falls on [square] of [terrain]: within its reach, and in a line of sight from where it sheds, as walls block it. */
    fun fallsOn(square: Square, terrain: Terrain): Boolean =
        from.feetTo(square) <= lit.glow.reaches && square in terrain.lineOfSight(from)

    /** The squares of [terrain] it falls on. */
    fun squares(terrain: Terrain): Set<Square> = terrain.lineOfSight(from).filterTo(mutableSetOf()) { from.feetTo(it) <= lit.glow.reaches }
}

/**
 * Each light and darkness a spell left on a creature still alive in this fight, in the order the fight keeps them: from
 * the square it was cast on, or from where its bearer stands, as a light it holds; none from a bearer with no square, nor
 * out of a fight. shortcut: a light ends with its caster's death, as nothing in play picks up what a creature dropped.
 */
internal val DndState.shed: List<Shed>
    get() {
        if (combat == null) return emptyList()
        return actors.values.filterNot { it.isDead }.flatMap { bearer ->
            bearer.effects.mapNotNull { effect ->
                val lit = effect.modifier as? Modifier.Lit ?: return@mapNotNull null
                (lit.at ?: squareOf(bearer))?.let { Shed(bearer, effect, lit, it) }
            }
        }
    }

/** Whether a spell's magical Darkness falls on [square] in this fight. */
internal fun DndState.magicallyDark(square: Square?): Boolean {
    val terrain = combat?.terrain ?: return false
    return square != null && shed.any { it.lit.glow is Glow.Darkness && it.fallsOn(square, terrain) }
}
