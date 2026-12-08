package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

private val AUTOMATION = mapOf("full" to Unit, "partial" to Unit, "text" to Unit)

/**
 * A feature read from its file: its name, its rules text, its passives, the uses its one resource counts, its activations, the variants
 * printed in it by their ids, whether it follows another feature's pick, and the spells it always gives by level.
 * Several resources, the choices it asks as a class option, and every other thing a feature may do (its spells cast
 * without a slot, its table, its familiar, and more) are not played yet.
 */
internal fun readFeature(item: Yaml): Decoded<FeatureEntry> = Keys.entry(item) {
    val (id, replaces) = base()
    val name = required("name", Values.words)
    val text = required("text", Values.words)
    required("automation", Values.oneOf(AUTOMATION))
    val written = optional("passives", PASSIVES).orEmpty()
    val used = optional("activations", Values.list(ACTIVATION)).orEmpty()
    val activations = used.mapNotNull {
        when (it) {
            is UsedFeature.OnTurn -> it.activation
            UsedFeature.SwapsInitiative -> null
        }
    }
    // Swapping Initiative is something the feature lets its bearer do whenever a fight starts.
    val passives = written + listOfNotNull(Passive.InitiativeSwap.takeIf { UsedFeature.SwapsInitiative in used })
    val uses = when (val resources = written("resources")) {
        is Yaml.Sequence -> if (resources.items.size > 1) null.also { notPlayed("resources") } else optional("resources", ONE_RESOURCE)
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> optional("resources", ONE_RESOURCE)
    }
    val spells = optional("spells", SPELLS_BY_LEVEL).orEmpty()
    val variants = optional("variants", Values.list(VARIANT)).orEmpty().toMap()
    val follows = optional("follows", Values.contentId) != null
    notPlayed(
        "table", "fromLevel", "perTier", "classTiers", "items", "whileActive", "spellAbility", "widens", "freeCastsFrom",
        "spellsBySlot", "preparedWith", "retype", "redice", "addsTo", "freeCast", "castsOnly", "swapCantrip", "hitType",
        "upcast", "prerequisite", "choices", "overrides", "variantPicks", "variantSwap", "familiar", "companion",
    )
    if (id != null && name != null && text != null) {
        FeatureEntry(id, replaces, name, passives, uses, activations, variants, spells, follows, text)
    } else {
        null
    }
}

// The one resource of a feature, as its uses: an empty list holds none.
private val ONE_RESOURCE: Reads<Feature.Uses> = { value, at, found -> Values.list(USES)(value, at, found)?.singleOrNull() }

/** One of the options printed in a feature, as Divine Order's Protector: its name and what it does all the time. */
private val VARIANT: Reads<Pair<String, Feature.Variant>> = Keys.map {
    val id = required("id", Values.words)
    val name = required("name", Values.words)
    val passives = optional("passives", PASSIVES).orEmpty()
    notPlayed("activations", "resources", "spells", "replaces", "choices")
    if (id != null && name != null) id to Feature.Variant(name, passives) else null
}

/** The spells a feature always gives, from each level written as a key, by id, in the order written. */
private val SPELLS_BY_LEVEL: Reads<Map<Level, List<ContentId>>> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> {
            val before = found.flaws.size
            val spells = value.entries.mapNotNull { (key, ids) ->
                val level = key.toIntOrNull()?.let(Level::parse) ?: null.also { found.flaws += Flaw("$at.$key", Problem.InvalidKey) }
                val read = Values.list(Values.contentId)(ids, "$at.$key", found)
                if (level != null && read != null) level to read else null
            }
            spells.toMap().takeIf { found.flaws.size == before }
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.NotRecord(value?.shape ?: Shape.Absent)) }
    }
}
