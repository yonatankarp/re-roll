package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/** The light sensitivities it has: its character's features', or its stat block's. */
private fun Actor.lightSensitivities(rulebook: Rulebook): List<LightSensitivity> =
    build?.passives?.filterIsInstance<Passive.LightSensitive>()?.map { it.sensitivity }
        ?: listOfNotNull(statBlock(rulebook).lightSensitivity)

/** Whether the light on [square] of [terrain] hampers its [roll]: never with no square. */
internal fun Actor.hamperedByLight(roll: LightSensitivity.Roll, terrain: Terrain, square: Square?, rulebook: Rulebook): Boolean {
    if (square == null) return false
    val light = terrain.light(square)
    val sunlit = terrain.inSunlight(square)
    return lightSensitivities(rulebook).any { it.hampers(roll, light, sunlit) }
}

/** Whether the light where [actor] stands in this fight hampers its [roll]: never out of a fight. */
internal fun DndState.hamperedByLight(actor: Actor, roll: LightSensitivity.Roll, rulebook: Rulebook): Boolean {
    val combat = combat ?: return false
    return actor.hamperedByLight(roll, combat.terrain, squareOf(actor), rulebook)
}
