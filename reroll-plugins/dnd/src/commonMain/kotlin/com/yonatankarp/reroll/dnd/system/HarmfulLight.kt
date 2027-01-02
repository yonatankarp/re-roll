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

/** The light sensitivities it has: its character's features', or its stat block's (in a form, with the features' it keeps). */
private fun Actor.lightSensitivities(rulebook: Rulebook): List<LightSensitivity> {
    val own = passives.filterIsInstance<Passive.LightSensitive>().map { it.sensitivity }
    return if (playsItsCharacter) own else own + listOfNotNull(statBlock(rulebook).lightSensitivity)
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
