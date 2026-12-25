package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText
import com.yonatankarp.reroll.importer.value.same
import kotlin.math.abs

// An encoding in the model's format plays only these shapes; everything else a spell does stays text only, since
// every wrong encoding met in testing came from what the format cannot say.
internal fun shapeProblems(encoded: Value.Mapping, duration: Value): List<String> {
    val resolution = encoded.mapAt("resolution")
    val damage = resolution?.itemsAt("damage").orEmpty()
    val effects = effectsOf(resolution)
    val problems = mutableListOf<String>()
    // A spell of one round, as one that deals its damage on casting, waits only with its riders for the next turn. A
    // spell's duration read from its text lasts until a turn's start or not at all, never until a rest.
    val oneRound = (duration as? Value.Mapping)?.get("until") != null
    if (damage.isNotEmpty() && duration != Value.Text("instantaneous") && !oneRound) {
        problems += "Damage that lasts over several turns can't be encoded."
    }
    if (damage.isEmpty() && effects.isEmpty()) problems += "The encoding does nothing."
    for (effect in effects) {
        val kind = effect.textAt("kind")
        if (kind in PLAIN_EFFECTS) continue
        val modifier = effect.mapAt("modifier")
        when {
            kind != "modifier" || modifier?.textAt("kind") != "bonus" -> problems += "The effect ${kind ?: "undefined"} can't be encoded yet."
            modifier.textAt("to") == "checks" -> problems += "A bonus to ability checks can't be encoded yet."
            !same(effect["duration"], duration) -> problems += "A bonus must last as long as the spell."
        }
    }
    return problems
}

// An encoding must take its numbers from the spell's own text, since one the schema reads can still be invented.
internal fun sourceProblems(encoded: Value.Mapping, description: String, range: String): List<String> {
    val text = description.lowercase()
    val problems = mutableListOf<String>()
    if (range.lowercase().startsWith("self") && encoded.mapAt("targeting")?.get("creatures") != null) {
        problems += "The range is Self, so the target must be self or an area around the caster."
    }
    problems += unwrittenBonuses(encoded, text)
    for (dice in diceIn(encoded)) {
        if (dice.lowercase() !in text) problems += "The dice $dice don't appear in the spell's text."
    }
    val resolution = encoded.mapAt("resolution")
    for (damage in resolution?.itemsAt("damage").orEmpty()) {
        val type = (damage as? Value.Mapping)?.textAt("type") ?: "undefined"
        if (type !in text) problems += "The damage type $type doesn't appear in the spell's text."
    }
    val kind = resolution?.textAt("kind")
    val ability = resolution?.textAt("ability")
    if (kind == "save" && (SAVE_WORDS[ability] ?: "undefined") !in text) {
        problems += "The $ability saving throw doesn't appear in the spell's text."
    }
    if (kind == "attack" && "attack" !in text) problems += "The spell's text doesn't mention an attack."
    // A spell whose attack is made with a weapon rolls the weapon's attack and damage, which the format's spell attack can't.
    if (kind == "attack" && weaponAttack.containsMatchIn(text)) problems += "The spell's attack is made with a weapon, not as a spell attack."
    return problems
}

// A bonus with no dice or number does nothing, and its number must be written in the spell's text.
private fun unwrittenBonuses(encoded: Value.Mapping, text: String): List<String> = effectsOf(encoded.mapAt("resolution")).mapNotNull { effect ->
    val modifier = effect.mapAt("modifier")
    if (effect.textAt("kind") != "modifier" || modifier?.textAt("kind") != "bonus") return@mapNotNull null
    val amount = modifier.mapAt("amount")
    val bonus = amount?.mapAt("bonus")
    val base = (bonus?.get("base") as? Value.Number)?.number ?: 0.0
    when {
        amount?.get("dice") == null && base == 0.0 && bonus?.itemsAt("add").orEmpty().isEmpty() -> "A bonus effect has no amount."
        base != 0.0 && numberText(abs(base)) !in text -> "The bonus ${numberText(base)} doesn't appear in the spell's text."
        else -> null
    }
}

/** Every dice expression written anywhere in [value], in the order written. */
internal fun diceIn(value: Value?): List<String> = when (value) {
    is Value.Sequence -> value.items.flatMap(::diceIn)
    is Value.Mapping -> value.entries.flatMap { (key, child) -> if (key == "dice" && child is Value.Text) listOf(child.text) else diceIn(child) }
    else -> emptyList()
}

// The effects a resolution applies: on a hit or a miss for an attack, on a failure or a success for a save, else its own.
private fun effectsOf(resolution: Value.Mapping?): List<Value.Mapping> = when (resolution?.textAt("kind")) {
    "automatic" -> resolution.itemsAt("effects")
    "attack" -> resolution.itemsAt("onHit") + resolution.itemsAt("onMiss")
    else -> resolution?.itemsAt("onFail").orEmpty() + resolution?.itemsAt("onSuccess").orEmpty()
}.filterIsInstance<Value.Mapping>()

// "make a melee attack with it", "one attack with the weapon": an attack made with a weapon, not a spell attack.
private val weaponAttack = Regex("""(?<!spell )\battacks? with (?:it|(?:the|a|that|your) (?:melee )?weapon)\b""")

private val PLAIN_EFFECTS = setOf("heal", "tempHp", "applyCondition", "removeCondition")

private val SAVE_WORDS = mapOf(
    "str" to "strength", "dex" to "dexterity", "con" to "constitution", "int" to "intelligence", "wis" to "wisdom", "cha" to "charisma",
)

/** The mapping under [name], or null where there is none or it is not a mapping. */
internal fun Value.Mapping.mapAt(name: String): Value.Mapping? = this[name] as? Value.Mapping
