package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.sight.lightAt
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/** The light sensitivities it has: its character's features', or its stat block's. */
private fun Actor.lightSensitivities(rulebook: Rulebook): List<LightSensitivity> =
    build?.passives?.filterIsInstance<Passive.LightSensitive>()?.map { it.sensitivity }
        ?: listOfNotNull(statBlock(rulebook).lightSensitivity)

/**
 * Whether the light on [square] of [terrain], as the ground's own light falls before any spell sheds its own, hampers
 * its [roll]: never with no square.
 */
internal fun Actor.hamperedByLight(roll: LightSensitivity.Roll, terrain: Terrain, square: Square?, rulebook: Rulebook): Boolean {
    if (square == null) return false
    return lightSensitivities(rulebook).any { it.hampers(roll, terrain.light(square), terrain.inSunlight(square)) }
}

/**
 * Whether the light where [actor] stands in this fight hampers its [roll], Bright Light from any source among it
 * ([lightAt]), and sunlight only where a spell's Darkness doesn't fall: never out of a fight.
 */
internal fun DndState.hamperedByLight(actor: Actor, roll: LightSensitivity.Roll, rulebook: Rulebook): Boolean {
    val terrain = combat?.terrain ?: return false
    val square = squareOf(actor) ?: return false
    val light = lightAt(square)
    val sunlit = terrain.inSunlight(square) && light == Light.Bright
    return actor.lightSensitivities(rulebook).any { it.hampers(roll, light, sunlit) }
}
