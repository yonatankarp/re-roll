package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

// When an attack roll hits the one using it (`hitByAttack: true`), for its Reaction alone, on itself: the attack's
// damage halved (`reduceDamage` with `halve: true`), as Uncanny Dodge, or cut by an amount, as Deflect Attacks, only
// against an attack whose damage includes a type `damagedBy` lists where it lists any. A cut's throw back (`deflect`)
// is told while the cut plays; a halving taken against some types only, one against ranged attacks alone, and any other
// cost, reach or resolution is told, as is any other key, and nothing plays.
internal fun Keys.dodging(): UsedFeature? {
    val toldBefore = told
    val trigger = required("trigger", RANGED_HIT_TRIGGER)
    if (trigger?.first == true) tellAt("trigger", "ranged")
    listOf("cost" to REACTION_ALONE, "targeting" to ITSELF).forEach { (key, expected) ->
        required(key, ANYTHING)
        if (!alike(written(key), expected)) tellAt(key, key)
    }
    val halves = alike(written("resolution"), HALVED)
    val cut = if (halves) null.also { required("resolution", ANYTHING) } else required("resolution", CUT_FROM_THE_HIT)
    if (halves && trigger?.second.orEmpty().isNotEmpty()) tellAt("trigger", "damagedBy")
    // Its label names the use, and the Reaction is offered by the feature's own name.
    val _ = optional("label", Values.words)
    notPlayed(*KnownKeys.activation.without("trigger", "label"))
    if (trigger == null || told - toldBefore != (cut?.deflects ?: 0)) return null
    return if (halves) UsedFeature.HalvesAHit else cut?.let { UsedFeature.CutsAHit(Passive.CutsAHit(it.amount, trigger.second)) }
}

// Whether a trigger is an attack roll hitting the one using it, with nothing else but the types of damage it is taken
// against and whether only a ranged attack sets it off.
internal fun Yaml?.isHitByAnAttack(): Boolean = this is Yaml.Mapping && alike(this["hitByAttack"], Yaml.TrueOrFalse(true)) &&
    entries.all { (key, _) -> key in HIT_KEYS }

private val HIT_KEYS = setOf("hitByAttack", "damagedBy", "ranged")

private val REACTION_ALONE = Yaml.Sequence.of(listOf(Yaml.Text("reaction")))

private val ITSELF = yamlOf("self" to Yaml.TrueOrFalse(true))

private val HALVED = yamlOf(
    "kind" to Yaml.Text("automatic"),
    "effects" to Yaml.Sequence.of(listOf(yamlOf("kind" to Yaml.Text("reduceDamage"), "halve" to Yaml.TrueOrFalse(true)))),
)

private fun yamlOf(vararg entries: Pair<String, Yaml>): Yaml = Yaml.Mapping.of(entries.toList())
