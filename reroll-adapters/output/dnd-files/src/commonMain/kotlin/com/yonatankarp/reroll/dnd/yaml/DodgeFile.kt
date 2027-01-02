package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys

// When an attack roll hits the one using it (`hitByAttack: true`, nothing else), for its Reaction alone, on itself:
// the attack's damage halved (`reduceDamage` with `halve: true`), as Uncanny Dodge. Any other cost, reach or resolution
// is told by it, as is any other key.
internal fun Keys.dodging(): UsedFeature? {
    required("trigger", ANYTHING)
    listOf("cost" to REACTION_ALONE, "targeting" to ITSELF, "resolution" to HALVED).forEach { (key, expected) ->
        required(key, ANYTHING)
        if (!alike(written(key), expected)) tellAt(key, key)
    }
    notPlayed(*KnownKeys.activation.without("trigger"))
    return UsedFeature.HalvesAHit.takeIf { allPlayed }
}

// Whether a trigger is an attack roll hitting the one using it, and nothing else.
internal fun Yaml?.isHitByAnAttack(): Boolean = alike(this, yamlOf("hitByAttack" to Yaml.TrueOrFalse(true)))

private val REACTION_ALONE = Yaml.Sequence.of(listOf(Yaml.Text("reaction")))

private val ITSELF = yamlOf("self" to Yaml.TrueOrFalse(true))

private val HALVED = yamlOf(
    "kind" to Yaml.Text("automatic"),
    "effects" to Yaml.Sequence.of(listOf(yamlOf("kind" to Yaml.Text("reduceDamage"), "halve" to Yaml.TrueOrFalse(true)))),
)

private fun yamlOf(vararg entries: Pair<String, Yaml>): Yaml = Yaml.Mapping.of(entries.toList())
