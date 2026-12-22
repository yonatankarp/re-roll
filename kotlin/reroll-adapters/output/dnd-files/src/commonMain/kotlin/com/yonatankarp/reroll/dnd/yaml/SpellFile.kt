package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val AUTOMATION = mapOf("full" to Unit, "partial" to Unit, "text" to Unit)

// A sentence that aims the spell at a creature or target the caster can see, as "a creature you can see within range".
private val SEEN = Regex("""\b(creatures?|targets?|humanoids?|beasts?|choice|object)\b[^.]*?\byou can see\b""", RegexOption.IGNORE_CASE)

private val LEVEL: Reads<Spell.Level> = { value, at, found ->
    Values.whole(least = 0, most = 9)(value, at, found)?.let(Spell.Level::of)
}

/**
 * A spell read from its file: its name, its level, the classes that learn it, its rules text, and the spell the rules cast in a fight,
 * made of its activation, its upcast, its cantrip growth and its Concentration, and whether it has the Ritual tag.
 * Its school, casting time and range are kept to be read. Moving its mark once it is cast ([MARK_MOVE]) is read where
 * it says it moves what the spell left. Its rules text says whether its creatures are ones its caster can see ([SEEN]).
 * Its components, casting it as a ritual and every other thing a spell may do (any
 * other action while it lasts, its use between fights, a companion it gives, and more) are told. A spell that does nothing the rules play in a fight is read with no spell, and what it does told.
 */
internal fun readSpell(item: Yaml): Decoded<SpellEntry> = Keys.entry(item) {
    val (id, replaces) = base()
    val name = required("name", Values.words)
    val level = required("level", LEVEL)
    // The school is told as not played, and kept as written to be read.
    required("school", Values.oneOf(emptyMap<String, Unit>(), Words.spellSchools.toSet()))
    val school = writtenText("school")
    val classes = required("classes", Values.list(Values.contentId))
    val castingTime = required("castingTime", Values.words)
    val ritual = optional("ritual", Values.trueOrFalse) == true
    if (ritual) tellAt("ritual", "ritual")
    val range = required("range", Values.words)
    required("components", Values.words)
    notPlayed("components")
    val lasts = required("duration", LASTS)
    val text = required("text", Values.words)
    required("automation", Values.oneOf(AUTOMATION))
    val cast = optional("activation", CAST)
    val upcast = optional("upcast", UPCAST)
    val cantrip = optional("cantrip", CANTRIP)
    val moved = if (written("lasting")?.let(::remarks) == true) optional("lasting", MARK_MOVE) else null.also { notPlayed("lasting") }
    notPlayed("scene", "granted", "spheres", "companion", "familiar")
    val other = tells {
        notPlayed("castRounds", "rolled")
        optional("outOfCombat", Values.oneOf(emptyMap<String, Unit>(), setOf("castingTime", "utility")))
    }
    if (!has("activation")) tellWhole("spell")
    val steps = Steps(upcast, cantrip)
    val spell = if (id != null && level != null && lasts != null && cast != null && !other) {
        spellOf(Spell.Id(id), level, lasts, cast, steps, moved, seen = text != null && SEEN.containsMatchIn(text))
    } else {
        null
    }
    steps.tellUntaken(this)
    if (id != null && name != null && level != null && classes != null && text != null && school != null &&
        castingTime != null && range != null
    ) {
        SpellEntry(
            id, replaces, name, level, classes, spell, text, acts(written("activation")), ritual, school, castingTime, range,
        )
    } else {
        null
    }
}

// Whether an action a spell gives while it lasts, written as [lasting], moves what the spell left (`remark`).
private fun remarks(lasting: Yaml): Boolean = when (lasting) {
    is Yaml.Mapping -> lasting["remark"] != null
    is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}
