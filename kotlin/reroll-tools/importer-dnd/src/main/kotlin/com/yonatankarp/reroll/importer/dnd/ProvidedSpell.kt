package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.draft.Checked
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

/**
 * An encoding of [source] written ahead of time, checked. It is either mechanics written by hand in the spell file's
 * own shape (`{mechanics: …}`), which may say more than a model may, or the model's format (`{encoding: …}`, null
 * where the spell stays text). Whether its pieces are well formed is D&D's own reader's to say; the checks after are
 * that it plays, that its numbers come from the spell's text and that it keeps to the shapes the format can say.
 */
internal fun checkProvided(encoding: Value, source: SpellSource): Checked {
    val facts = checkNotNull(source.facts) { "${source.name} has no parsed facts" }
    return if (encoding is Value.Mapping && encoding["mechanics"] != null) {
        checkMechanics(encoding, source.slug, facts)
    } else {
        checkEncoding(encoding, source.slug, facts)
    }
}

// Mechanics written by hand are read as the spell's own, and their dice must be in its text. Taken, they are kept as
// written, so the rules file approved from them reads the same.
private fun checkMechanics(provided: Value.Mapping, slug: String, facts: SpellFacts): Checked {
    val mechanics = provided.mapAt("mechanics") ?: return rejected(listOf("The mechanics must be a map."))
    val inner = unrecognized(mechanics, MECHANICS)
    val outer = unrecognized(provided, setOf("mechanics"))
    val known = mechanics.entries.filter { it.first in MECHANICS }
    val refusals = refusalsOf(SPELLS, Value.Mapping(factsEntry(slug, facts, PROBE, emptyList()) + known))
    if (refusals.isNotEmpty()) return rejected(listOfNotNull(inner, outer) + refusals)
    val names = known.map { it.first }.toSet()
    val problems = listOfNotNull(
        inner,
        "Mechanics written by hand must play, so automation can't be text.".takeIf { mechanics["automation"] == Value.Text("text") },
        "Mechanics need an activation, or why the spell needs none.".takeIf { names.none { it in PURPOSES } },
        outer,
    ) + missingDice(Value.Mapping(known), facts.description)
    return if (problems.isEmpty()) Checked.Passed(provided) else rejected(problems)
}

// The model's format: its targeting and resolution read as a spell's activation, then held to the spell's text before
// any higher-level slot or cantrip upgrade, and to the shapes the format plays.
internal fun checkEncoding(provided: Value, slug: String, facts: SpellFacts): Checked {
    if (provided !is Value.Mapping) return rejected(listOf("An encoding must be a map."))
    val outer = unrecognized(provided, setOf("encoding"))?.let(Checked::Problem)
    val encoding = when (val written = provided["encoding"]) {
        Value.Null -> return if (outer == null) Checked.Passed(Value.Mapping(listOf("encoding" to Value.Null))) else Checked.Rejected(listOf(outer))
        is Value.Mapping -> written
        else -> return Checked.Rejected(listOfNotNull(Checked.Problem("An encoding is a map or null."), outer))
    }
    // Keys the format does not have are told at the encoding they were written in.
    val inner = unrecognized(encoding, ENCODED)?.let { Checked.Problem(it, "encoding") }
    if (encoding["targeting"] == null || encoding["resolution"] == null) {
        return Checked.Rejected(listOfNotNull(inner, Checked.Problem("An encoding needs its targeting and resolution."), outer))
    }
    val probe = probeOf(slug, facts, encoding)
    val unread = creatureTypeProblems(encoding, "encoding") + toldInFormat(refusalsOf(SPELLS, probe), probe, baseRules(facts.description))
    if (unread.isNotEmpty()) return Checked.Rejected(listOfNotNull(inner, outer) + unread.map(Checked::Problem))
    val shaped = shapedEncoding(probe, encoding)
    val problems = listOfNotNull(inner, outer) +
        (sourceProblems(shaped, baseRules(facts.description), facts.range) + shapeProblems(shaped, facts.duration)).map(Checked::Problem)
    return if (problems.isEmpty()) Checked.Passed(Value.Mapping(listOf("encoding" to shaped))) else Checked.Rejected(problems)
}

// The spell as it would be cast with [encoding], a slot spent where it is not a cantrip, for D&D's reader to read.
private fun probeOf(slug: String, facts: SpellFacts, encoding: Value.Mapping): Value.Mapping {
    val cost = listOf(Value.Text("action")) + listOfNotNull(Value.Text("slot").takeIf { facts.level > 0 })
    val activation = Value.Mapping(
        listOf("cost" to Value.Sequence(cost)) + listOf("targeting", "resolution").map { it to checkNotNull(encoding[it]) },
    )
    val scaling = listOf("upcast", "cantrip").mapNotNull { name -> encoding[name]?.let { name to it } }
    return Value.Mapping(factsEntry(slug, facts, PROBE, emptyList()) + listOf("automation" to Value.Text("partial"), "activation" to activation) + scaling)
}

// D&D's reader's refusals of a probe, told as the model's format has them: dice the reader refuses that the spell's
// [description] does not write are told as any such dice are, and the rest at their place under `encoding`, where the
// probe's activation holds the format's targeting and resolution.
private fun toldInFormat(refusals: List<String>, probe: Value.Mapping, description: String): List<String> = refusals.map { refusal ->
    val path = refusal.substringBefore(": ")
    val steps = path.split('.')
    val at = steps.fold<String, Value?>(probe) { value, step ->
        when (value) {
            is Value.Mapping -> value[step]
            is Value.Sequence -> step.toIntOrNull()?.let(value.items::getOrNull)
            else -> null
        }
    }
    val dice = (at as? Value.Text)?.text?.takeIf { steps.last() == "dice" }
    when {
        dice != null && dice.lowercase() !in description.lowercase() -> "The dice $dice don't appear in the spell's text."
        steps.first() == "activation" -> "encoding.${refusal.removePrefix("activation.")}"
        steps.first() in ENCODED -> "encoding.$refusal"
        else -> refusal
    }
}

// Each creature type under [value] that is not one of the rules' own, at its [path], as the format's schema refused it.
private fun creatureTypeProblems(value: Value?, path: String): List<String> = when (value) {
    is Value.Sequence -> value.items.flatMapIndexed { index, item -> creatureTypeProblems(item, "$path.$index") }
    is Value.Mapping -> value.entries.flatMap { (key, child) ->
        if (key == "creatureTypes" && child is Value.Sequence) {
            child.items.withIndex().filter { (_, type) -> type is Value.Text && type.text !in DndWords.creatureTypes }
                .map { (index) -> "$path.$key.$index: must be a lowercase creature type" }
        } else {
            creatureTypeProblems(child, "$path.$key")
        }
    }
    else -> emptyList()
}

// The encoding as the format's first drafts were written: every default its schema fills and each map's keys in the
// schema's order, so a draft and the rules approved from it read alike. One that schema refuses, though D&D's reader
// reads it, is kept as written.
private fun shapedEncoding(probe: Value.Mapping, encoding: Value.Mapping): Value.Mapping {
    val shaped = OldSpellSchema.read(yamlOf(probe)) ?: return Value.Mapping(encoding.entries.filter { it.first in ENCODED })
    val activation = checkNotNull(shaped.mapAt("activation"))
    return Value.Mapping(
        listOf("targeting", "resolution").map { it to checkNotNull(activation[it]) } +
            listOf("upcast", "cantrip").mapNotNull { name -> shaped[name]?.let { name to it } },
    )
}

// Each dice expression in [mechanics] that the spell's [description] does not write.
private fun missingDice(mechanics: Value.Mapping, description: String): List<String> {
    val text = description.lowercase()
    return diceIn(mechanics).filter { it.lowercase() !in text }.map { "The dice $it don't appear in the spell's text." }
}

/** The spell's rules before what a higher-level slot or a cantrip's growth adds, which no encoding plays. */
internal fun baseRules(description: String): String = higherLevels.split(description).firstOrNull().orEmpty().trimmed()

// Problems each about the whole of what was written or its text.
private fun rejected(problems: List<String>) = Checked.Rejected(problems.map(Checked::Problem))

// The keys of [mapping] beyond [allowed], told as one problem, or null where there are none.
private fun unrecognized(mapping: Value.Mapping, allowed: Collection<String>): String? {
    val extra = mapping.entries.map { it.first }.filter { it !in allowed }
    return when (extra.size) {
        0 -> null
        1 -> "Unrecognized key: \"${extra.single()}\""
        else -> "Unrecognized keys: ${extra.joinToString(", ") { "\"$it\"" }}"
    }
}

private val higherLevels = JsRegex("""Using a Higher-Level Spell Slot\.|Cantrip Upgrade\.""")

// The spell file's keys an encoding written by hand gives; the rest come from the book's text.
internal val MECHANICS = listOf(
    "automation", "activation", "lasting", "scene", "granted", "rolled", "spheres", "castRounds", "outOfCombat",
    "companion", "familiar", "upcast", "cantrip",
)

// What a spell's mechanics give in place of an activation: why it needs none.
private val PURPOSES = setOf("activation", "outOfCombat", "companion", "familiar")

// The keys of an encoding in the model's format.
private val ENCODED = listOf("targeting", "resolution", "upcast", "cantrip")

// The plugin a spell is read under while its encoding is checked, before any plugin is named.
private const val PROBE = "draft"

internal const val SPELLS = "spells"
