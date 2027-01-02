package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.Invocation
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val AUTOMATION =
    mapOf("full" to FeatureEntry.Automation.Full, "partial" to FeatureEntry.Automation.Partial, "text" to FeatureEntry.Automation.Text)

/**
 * A feature read from its file: its name, its rules text, whether its content only tells what it does, its passives, the
 * uses its one resource counts, its activations, the variants printed in it by their ids and what each asks once picked,
 * whether it follows another feature's pick, the spells it always gives by level, what a character needs to take it
 * as a class's option, the spells taking it asks for, the pool whose uses cast its spells without a slot, and the
 * character level it starts at. Several resources and every other thing a feature may do (its spells cast without a
 * slot any other way, its table, its familiar, and more) are not played yet.
 */
internal fun readFeature(item: Yaml): Decoded<FeatureEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val text = required("text", Values.words)
    val automation = required("automation", Values.oneOf(AUTOMATION))
    val written = optional("passives", PASSIVES).orEmpty()
    val used = optional("activations", Values.list(ACTIVATION)).orEmpty()
    val activations = used.mapNotNull {
        when (it) {
            is UsedFeature.OnTurn -> it.activation
            UsedFeature.SwapsInitiative, is UsedFeature.RollsAgain, is UsedFeature.StrikesBack, is UsedFeature.Lucky, UsedFeature.ActionStrike,
            is UsedFeature.Rides, UsedFeature.HalvesAHit, is UsedFeature.CutsAHit,
            -> null
        }
    }
    // A feature whose every activation is a cut of a hit and that overrides another's (`overrides`) gives its cut in
    // place of that one's, offered as that feature's Reaction, as Deflect Energy in place of Deflect Attacks'; an
    // override of anything else is told.
    val overridden = optional("overrides", OVERRIDDEN)
    val cuts = used.filterIsInstance<UsedFeature.CutsAHit>().map { it.cut }
    val overriding = overridden != null && cuts.isNotEmpty() && cuts.size == used.size
    if (has("overrides") && !overriding) tellAt("overrides", "overrides")
    val cutsGiven = overridden?.takeIf { overriding }?.let { of -> cuts.map { Passive.ReplacesACut(of, it) } } ?: cuts
    // Swapping Initiative is something the feature lets its bearer do whenever a fight starts, making a foe roll again
    // whenever one hits it, spending a Luck Point before its own saves and checks, using it on its own hit, and halving
    // or cutting a hit on it.
    val passives = written + listOfNotNull(Passive.InitiativeSwap.takeIf { UsedFeature.SwapsInitiative in used }) +
        used.filterIsInstance<UsedFeature.RollsAgain>().map { Passive.RollAgain(it.spends, it.seen) } +
        used.filterIsInstance<UsedFeature.Lucky>().map { Passive.Lucky(it.spends, it.tests) } +
        used.filterIsInstance<UsedFeature.StrikesBack>().map { it.strikes } +
        used.filterIsInstance<UsedFeature.Rides>().map { it.rider } +
        listOfNotNull(Passive.HalvesAHit.takeIf { UsedFeature.HalvesAHit in used }) + cutsGiven +
        optional("redice", MARK_DICE).orEmpty()
    val uses = when (val resources = written("resources")) {
        is Yaml.Sequence -> if (resources.items.size > 1) null.also { notPlayed("resources") } else optional("resources", ONE_RESOURCE)
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> optional("resources", ONE_RESOURCE)
    }
    val spells = optional("spells", SPELLS_BY_LEVEL).orEmpty()
    val variants = optional("variants", Values.list(VARIANT)).orEmpty()
    val prerequisite = optional("prerequisite", PREREQUISITE) ?: Invocation.Prerequisite.NONE
    val asks = optional("choices", Values.list(FEATURE_CHOICE)).orEmpty()
    val follows = optional("follows", Values.contentId) != null
    val freeCasts = freeCastsWith(uses)
    notPlayed(
        "table", "perTier", "classTiers", "items", "whileActive", "spellAbility", "widens", "freeCastsFrom",
        "spellsBySlot", "preparedWith", "retype", "addsTo", "castsOnly", "swapCantrip", "hitType",
        "upcast", "variantPicks", "variantSwap", "familiar", "companion",
    )
    // The character level it starts at, as a goliath's Large Form at 5; anything but a level 1 to 20 is refused, so the
    // feature never plays earlier than written.
    val starts = optional("fromLevel", Values.whole(least = 1, most = 20))?.let(Level::of) ?: Level.of(1)
    if (id != null && name != null && text != null && automation != null) {
        val variantAsks = variants.associate { (variantId, read) -> variantId to read.asks }
        FeatureEntry(
            id, replaces, library, name, passives, uses, activations, variants.associate { (variantId, read) -> variantId to read.variant },
            spells, follows, text, automation, prerequisite, asks, variantAsks, freeCasts, starts,
        )
    } else {
        null
    }
}

/**
 * The pool whose uses cast the feature's spells without a slot, one a cast, as Favored Enemy's `resource`: the
 * feature's own [uses]. Cast so once a rest each, at will, only some ways (on the caster alone, with a Bonus Action, at
 * a higher level, several uses a cast) or with another feature's uses, it is told and the spells are cast with slots.
 */
private fun Keys.freeCastsWith(uses: Feature.Uses?): Pool? {
    val how = written("freeCast")
    if (how !is Yaml.Mapping || how.entries.none { (key, _) -> key == "resource" }) return null.also { notPlayed("freeCast") }
    return optional("freeCast", FREE_CAST)?.let { pool -> pool.takeIf { it == uses?.pool } ?: tellAt("freeCast", "resource") }
}

// How a feature's spells are cast without a slot: spending a use of the pool it names, and nothing else said of it.
private val FREE_CAST: Reads<Pool> = Keys.map {
    val pool = required("resource", POOL)
    notPlayed("minutes", "slotLevel", "self", "perLevel", "whileIn", "bonusAction", "count")
    pool?.takeIf { allPlayed }
}

// The feature another overrides; the labels of its activations it overrides are read, as it has one activation.
private val OVERRIDDEN: Reads<Feature.Id> = Keys.map {
    val feature = required("feature", Values.contentId)
    val _ = optional("labels", Values.list(Values.words))
    feature?.let(Feature::Id)
}

// The one resource of a feature, as its uses: an empty list holds none.
private val ONE_RESOURCE: Reads<Feature.Uses> = { value, at, found -> Values.list(USES)(value, at, found)?.singleOrNull() }

// One of the options printed in a feature, by its id: the variant, and what picking it asks.
private class ReadVariant(val variant: Feature.Variant, val asks: List<VariantChoice>)

/**
 * One of the options printed in a feature, as Divine Order's Protector or Primal Order's Magician: its name, what it
 * does all the time and what picking it asks.
 */
private val VARIANT: Reads<Pair<String, ReadVariant>> = Keys.map {
    val id = required("id", Values.words)
    val name = required("name", Values.words)
    val passives = optional("passives", PASSIVES).orEmpty()
    val asks = optional("choices", Values.list(VARIANT_CHOICE)).orEmpty()
    notPlayed("activations", "resources", "spells", "replaces")
    if (id != null && name != null) id to ReadVariant(Feature.Variant(id, name, passives), asks) else null
}

private val CANTRIP_NEEDED = mapOf(
    "damage" to Invocation.Prerequisite.Cantrip.Damage,
    "attack" to Invocation.Prerequisite.Cantrip.Attack,
)

/** What a character needs to take a feature as a class's option: a class level, other features, a kind of cantrip. */
private val PREREQUISITE: Reads<Invocation.Prerequisite> = Keys.map {
    val level = optional("level", Values.whole(least = 1, most = 20))?.let(Level::of)
    val features = optional("features", Values.list(Values.contentId)).orEmpty().map(Feature::Id)
    val cantrip = optional("cantrip", Values.oneOf(CANTRIP_NEEDED))
    Invocation.Prerequisite(level, features.toSet(), cantrip)
}

/** The dice a feature gives the marks of its bearer's spells, each under the spell's id, as Foe Slayer's. */
private val MARK_DICE: Reads<List<Passive>> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> value.entries.mapNotNull { (key, dice) ->
            val spell = Values.contentId(Yaml.Text(key), "$at.$key", found)
            DICE(dice, "$at.$key", found)?.let { rolled -> spell?.let { Passive.MarkDice(Spell.Id(it), rolled) } }
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.NotRecord(value?.shape ?: Shape.Absent)) }
    }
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
