package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.Built
import com.yonatankarp.reroll.importer.draft.Checked
import com.yonatankarp.reroll.importer.draft.ImportKind
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

/**
 * D&D's spells cut from a book's spell text ([splitSpells]) and drafted: each takes its name, level, school, classes,
 * casting time, range, components, duration and text from the book, and its mechanics from a reviewed spell of the
 * rules with the same text, from mechanics written by hand, or from an encoding in the model's format, which never
 * claims to play the spell in full.
 */
object SpellImportKind : ImportKind<SpellSource> {
    override val idPrefix = "spell"

    override fun split(text: String): List<SpellSource> = splitSpells(text)

    override fun validateProvided(encoding: Value, source: SpellSource): Checked = checkProvided(encoding, source)

    override fun job(source: SpellSource) = spellJob(source)

    // A reviewed spell lends its mechanics only where they play something and its text says what the book's does.
    override fun matchesReference(source: SpellSource, reference: Value): Boolean {
        val facts = checkNotNull(source.facts) { "${source.name} has no parsed facts" }
        return reference is Value.Mapping && reference.textAt("automation") != "text" &&
            words(reference.textAt("text").orEmpty()) == words(facts.description)
    }

    override fun build(source: SpellSource, draft: Value?, reference: Value?, plugin: String, knownIds: List<String>): Built {
        val facts = checkNotNull(source.facts) { "${source.name} has no parsed facts" }
        val notes = mutableListOf<String>()
        val classes = facts.classNames.mapNotNull { name ->
            knownIds.find { it.endsWith(":class/${slugOf(name)}") } ?: null.also { notes += "unknown class dropped: $name" }
        }
        val head = factsEntry(source.slug, facts, plugin, classes)

        val hand = (draft as? Value.Mapping)?.mapAt("mechanics")
        if (hand != null) {
            notes += "mechanics written by hand"
            return Built(Value.Mapping(head + hand.entries), notes)
        }

        val encoded = (draft as? Value.Mapping)?.mapAt("encoding")
        val cost = costOf(facts)
        val casting = castingOf(facts)
        val isReaction = casting.startsWith("reaction")
        val reactsToDamage = casting.contains("taking damage")
        // No trigger answers a spell cast after hitting, so it could otherwise be cast without the hit.
        val afterHit = casting.contains("after hitting")

        val reviewed = reference as? Value.Mapping
        val reused = reviewed?.takeIf { it.isSet("activation") }
        var activation: Value? = null
        var automation: Value = Value.Text("text")
        if (reused != null) {
            activation = reused["activation"]
            automation = reused["automation"] ?: automation
            notes += "mechanics reused from ${reused.textAt("id")}"
        } else if (encoded != null && cost != null && !afterHit && (!isReaction || casting.contains("hit by an attack") || reactsToDamage)) {
            val trigger = (if (reactsToDamage) "damaged" else "hitByAttack").takeIf { isReaction }
            activation = Value.Mapping(
                listOfNotNull(
                    "cost" to cost,
                    trigger?.let { "trigger" to Value.Mapping(listOf(it to Value.Flag(true))) },
                    encoded["targeting"]?.let { "targeting" to it },
                    encoded["resolution"]?.let { "resolution" to spellAttack(it) },
                ),
            )
            // Wrong mechanics sometimes passed every check in testing, so an encoding never claims to play in full.
            automation = Value.Text("partial")
        } else if (encoded != null) {
            notes += "mechanics dropped: casting time isn't supported yet"
        }

        // Scaling comes with the mechanics it scales, from the reviewed spell or else from the encoding.
        val scaling = reused ?: encoded?.takeIf { activation != null }
        val upcast = scaling?.get("upcast").orElse(reviewed?.get("upcast"))
        val cantrip = scaling?.get("cantrip").orElse(reviewed?.get("cantrip"))
        val lent = listOf("lasting", "granted", "rolled").mapNotNull { name -> reviewed?.takeIf { it.isSet(name) }?.let { name to checkNotNull(it[name]) } }
        val entry = head + listOfNotNull(
            "automation" to automation,
            activation?.let { "activation" to it },
        ) + lent + listOfNotNull(
            upcast?.takeIf(::truthy)?.let { "upcast" to it },
            cantrip?.takeIf(::truthy)?.let { "cantrip" to it },
        )
        return Built(Value.Mapping(entry), notes)
    }
}

/** The entry's part the book's text gives: its id under [plugin], its facts, and the [classes] by id. */
internal fun factsEntry(slug: String, facts: SpellFacts, plugin: String, classes: List<String>): List<Pair<String, Value>> = listOf(
    "id" to Value.Text("$plugin:spell/$slug"),
    "name" to Value.Text(facts.name),
    "level" to Value.Number(facts.level.toDouble()),
    "school" to Value.Text(facts.school),
    "classes" to Value.Sequence(classes.map(Value::Text)),
    "castingTime" to Value.Text(facts.castingTime),
    "ritual" to Value.Flag(facts.ritual),
    "range" to Value.Text(facts.range),
    "components" to Value.Text(facts.components),
    "duration" to facts.duration,
    "text" to Value.Text(facts.description.ifEmpty { facts.name }),
)

// A spell's casting time in lower case, a leading count of one left off, as older books print "1 action".
private fun castingOf(facts: SpellFacts): String = leadingOne.replace(facts.castingTime.lowercase(), "")

// What casting the spell costs in a fight, a slot beside it where it is no cantrip; null for a casting time that takes
// longer, which no fight plays.
private fun costOf(facts: SpellFacts): Value? {
    val casting = castingOf(facts)
    val slot = listOfNotNull(Value.Text("slot").takeIf { facts.level > 0 })
    val spent = when {
        casting.startsWith("bonus action") -> "bonusAction"
        casting.startsWith("reaction") -> "reaction"
        casting.startsWith("action") -> "action"
        else -> return null
    }
    return Value.Sequence(listOf(Value.Text(spent)) + slot)
}

// A spell attack always rolls with the caster's spell attack bonus, so no number an encoding gives is kept.
private fun spellAttack(resolution: Value): Value =
    if (resolution.kind == "attack" && resolution is Value.Mapping) resolution.with("attack" to Value.Mapping(listOf("type" to Value.Text("spell")))) else resolution

// This value, or [other] where this is missing or null.
private fun Value?.orElse(other: Value?): Value? = if (this == null || this == Value.Null) other else this

/** A text's words in lower case, everything else one space, to compare two texts' words. */
internal fun words(text: String): String = notWord.replace(text.lowercase(), " ").trimmed()

private val leadingOne = JsRegex("""^1\s+""")
private val notWord = JsRegex("[^a-z0-9]+", "g")
