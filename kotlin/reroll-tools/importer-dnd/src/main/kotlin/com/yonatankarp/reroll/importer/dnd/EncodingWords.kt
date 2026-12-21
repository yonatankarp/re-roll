package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText

/**
 * What an encoding in the model's format does, in plain English: who it affects, the roll and what follows it. A
 * reviewing model compares this with the book's text, which it cannot do reliably with JSON.
 */
internal fun describeEncoding(encoded: Value.Mapping): String {
    val resolution = encoded.mapAt("resolution") ?: Value.Mapping(emptyList())
    val target = "Affects ${targetText(encoded.mapAt("targeting") ?: Value.Mapping(emptyList()))}."
    val damage = resolution.itemsAt("damage").filterIsInstance<Value.Mapping>()
    return when (resolution.textAt("kind")) {
        "attack" -> "$target One spell attack roll per target. On a hit: ${damageText(damage)}. On a miss: nothing."
        "save" -> {
            val success = if (resolution.textAt("onSuccessDamage") == "half") "half damage" else "nothing"
            val failed = (listOfNotNull(damageText(damage).takeIf { damage.isNotEmpty() }) + effectTexts(resolution.itemsAt("onFail"))).joinToString("; ")
            val ability = ABILITY_NAMES[resolution.textAt("ability")] ?: "undefined"
            "$target Each target makes one $ability saving throw. On a failure: $failed. On a success: $success."
        }
        else -> {
            val parts = listOfNotNull(damageText(damage).takeIf { damage.isNotEmpty() }) + effectTexts(resolution.itemsAt("effects"))
            "$target No roll. Each target ${parts.joinToString("; ")}."
        }
    }
}

private fun targetText(targeting: Value.Mapping): String {
    if (targeting["self"] != null) return "the caster"
    val range = when (val written = targeting["range"]) {
        is Value.Number -> "within ${numberText(written.number)} feet"
        Value.Text("touch") -> "by touch"
        else -> "around the caster"
    }
    val who = if (targeting.textAt("side") == "enemy") "enemy" else "ally"
    val area = targeting.mapAt("area")
    return if (area != null) {
        "every $who in a ${shown(area["radius"])}-foot ${shown(area["shape"])} $range"
    } else {
        "${shown(targeting["creatures"])} $who creature(s) $range"
    }
}

private fun damageText(damage: List<Value.Mapping>): String =
    damage.joinToString(" and ") { "${amountText(it.mapAt("amount"))} ${shown(it["type"])} damage" }

private fun effectTexts(effects: List<Value>): List<String> = effects.filterIsInstance<Value.Mapping>().map(::effectText)

private fun effectText(effect: Value.Mapping): String {
    val modifier = effect.mapAt("modifier")
    return when (effect.textAt("kind")) {
        "heal" -> "regains ${amountText(effect.mapAt("amount"))} hit points"
        "tempHp" -> "gains ${amountText(effect.mapAt("amount"))} temporary hit points"
        "applyCondition" -> {
            val repeats = if (effect.isSet("repeatSave")) ", repeating the save at the end of each of its turns" else ""
            val ends = if (effect.isSet("endsOnDamage")) ", ending if it takes damage" else ""
            "has the ${shown(effect["condition"])} condition$repeats$ends"
        }
        "removeCondition" -> "loses the ${shown(effect["condition"])} condition"
        "modifier" if modifier?.textAt("kind") == "bonus" ->
            "adds ${amountText(modifier.mapAt("amount"))} to ${shown(modifier["to"])} for the spell's duration"
        else -> shown(effect["kind"])
    }
}

// An amount's dice, its number where it is not zero and each term added, the caster's modifier in words.
private fun amountText(amount: Value.Mapping?): String {
    val bonus = amount?.mapAt("bonus")
    val terms = listOfNotNull(amount?.get("dice")?.let(::shown), bonus?.get("base")?.takeIf(::truthy)?.let(::shown)) +
        bonus?.itemsAt("add").orEmpty().map { term ->
            val kind = (term as? Value.Mapping)?.get("kind")
            if (kind == Value.Text("spellMod")) "the caster's spellcasting modifier" else shown(kind)
        }
    return terms.joinToString(" + ")
}

// A value as it reads in a sentence: text as it is, a number as it is written, anything missing as undefined.
private fun shown(value: Value?): String = when (value) {
    is Value.Text -> value.text
    is Value.Number -> numberText(value.number)
    is Value.Flag -> value.flag.toString()
    Value.Null -> "null"
    null, is Value.Sequence, is Value.Mapping -> "undefined"
}

private val ABILITY_NAMES = mapOf(
    "str" to "Strength", "dex" to "Dexterity", "con" to "Constitution", "int" to "Intelligence", "wis" to "Wisdom", "cha" to "Charisma",
)
