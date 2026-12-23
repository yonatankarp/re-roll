package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

private val HARMFUL = mapOf("sunlight" to LightSensitivity.Harmful.Sunlight, "bright" to LightSensitivity.Harmful.Bright)

private val ROLLS = mapOf(
    "attacks" to LightSensitivity.Roll.Attacks,
    "saves" to LightSensitivity.Roll.Saves,
    "checks" to LightSensitivity.Roll.Checks,
)

/**
 * A sensitivity to light (`lightSensitive`): the `light` that harms the creature, sunlight or any Bright Light, and the
 * rolls it has Disadvantage on there (`disadvantage`). The damage it takes there (`damage`) is told, and the rest plays
 * without it.
 */
internal fun Keys.lightSensitivity(): LightSensitivity? {
    val light = required("light", Values.oneOf(HARMFUL))
    val rolls = optional("disadvantage", Values.list(Values.oneOf(ROLLS))).orEmpty()
    // shortcut: the damage a creature takes starting its turn in sunlight is told and left out, so it would play
    // stronger in sunlight; a sunlit fight does not field it (startFight). Play it when damage from where a creature
    // starts its turn is built.
    val before = told
    notPlayed("damage")
    return light?.let { LightSensitivity(it, rolls.toSet(), burns = told > before) }
}
