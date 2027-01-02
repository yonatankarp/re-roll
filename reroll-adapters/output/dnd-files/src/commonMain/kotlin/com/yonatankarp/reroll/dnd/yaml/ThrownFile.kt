package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A vial or flask thrown, as Acid, from gear's `activation`: with the action alone (`cost: [action]`), at one foe
 * (`targeting`: `creatures: 1`, a whole `range`, `side: enemy`, and the `creatureTypes` it is thrown at, where it names
 * any), which makes a saving throw (`resolution`: `kind: save`, its `ability`, a `dc` worked out from the thrower, and
 * one `damage` taken on a failure, none on a success, nothing else on either). Any other activation is told whole,
 * its keys left unchecked; null where none is written.
 */
internal fun Keys.thrown(): Item.Thrown? {
    if (!has("activation")) return null
    if (!written("activation").isAThrow()) return null.also { notPlayed("activation") }
    return required("activation", THROW)
}

private val THROW: Reads<Item.Thrown> = Keys.map {
    required("cost", ANYTHING)
    val reach = required("targeting", THROWN_AT)
    val save = required("resolution", THROWN_SAVE)
    if (reach != null && save != null) Item.Thrown(save.ability, save.dc, save.damage, reach.feet, reach.types) else null
}

// How far a throw reaches, and the only creature types it is thrown at, if any.
private class Reach(val feet: Int, val types: Set<CreatureType>)

private val THROWN_AT: Reads<Reach> = Keys.map {
    required("creatures", ANYTHING)
    required("side", ANYTHING)
    val feet = required("range", Values.whole(least = 1))
    val types = optional("creatureTypes", Values.list(Values.oneOf(Words.creatureTypes), atLeastOne = true)).orEmpty()
    feet?.let { Reach(it, types.toSet()) }
}

// The save a throw forces: its ability, its DC and the damage a failure takes.
private class Save(val ability: Ability, val dc: Formula, val damage: Damage)

private val THROWN_SAVE: Reads<Save> = Keys.map {
    required("kind", ANYTHING)
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", FORMULA)
    val damage = required("damage", Values.list(DEALT))?.singleOrNull()
    optional("onFail", ANYTHING)
    optional("onSuccess", ANYTHING)
    if (ability != null && dc != null && damage != null && allPlayed) Save(ability, dc, damage) else null
}

private val THROWN_AT_KEYS = setOf("creatures", "range", "side", "creatureTypes")

private val THROWN_SAVE_KEYS = setOf("kind", "ability", "dc", "damage", "onFail", "onSuccess")

// Whether an activation is a throw as [thrown] reads one, each of its maps holding nothing it does not read.
private fun Yaml?.isAThrow(): Boolean {
    val activation = this as? Yaml.Mapping ?: return false
    val targeting = activation["targeting"] as? Yaml.Mapping ?: return false
    val resolution = activation["resolution"] as? Yaml.Mapping ?: return false
    return activation.entries.map { it.first }.toSet() == setOf("cost", "targeting", "resolution") &&
        activation["cost"].items.map { it.text } == listOf("action") &&
        targeting.entries.all { it.first in THROWN_AT_KEYS } && targeting["creatures"].number == 1.0 &&
        targeting["side"].text == "enemy" && (targeting["range"].number ?: 0.0) >= 1.0 &&
        resolution.entries.all { it.first in THROWN_SAVE_KEYS } && resolution["kind"].text == "save" &&
        resolution["damage"].items.size == 1 && resolution["onFail"].leavesNothing && resolution["onSuccess"].leavesNothing
}

// Whether what a save leaves is nothing: not written, or an empty list.
private val Yaml?.leavesNothing: Boolean get() = this == null || (this is Yaml.Sequence && items.isEmpty())
