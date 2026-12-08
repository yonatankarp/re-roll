package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The few amounts whose meaning the rules play as a whole rather than as a number worked out: a flat bonus, as Defense's
 * +1, and a bonus of one term alone, as Alert's Proficiency Bonus or Dwarven Toughness's character level. Each looks at
 * an amount already checked, and says null or false for any other.
 */
internal object AmountShapes {
    /** The whole number an amount of a bonus alone adds, with no dice and no terms, or null. */
    fun flat(amount: Yaml?): Int? {
        val bonus = onlyBonus(amount) ?: return null
        val base = bonus["base"]
        val noTerms = bonus["add"]?.let { items(it)?.isEmpty() } ?: true
        val whole = when (base) {
            is Yaml.Number -> base.value.takeIf { base.shape == Shape.Number }
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        return if (whole != null && noTerms && othersThanBaseAndAdd(bonus).isEmpty()) whole.toInt() else null
    }

    /** Whether an amount is a bonus of the one term of [kind] alone, with nothing else in the term, the bonus or the amount. */
    fun termAlone(amount: Yaml?, kind: String): Boolean = onlyBonus(amount)?.let { formulaOfTermAlone(it, kind) } ?: false

    /** Whether a formula adds the one term of [kind] alone to no base, with nothing else in the term or the formula. */
    fun formulaOfTermAlone(formula: Yaml?, kind: String): Boolean {
        val written = formula?.let(::mapping) ?: return false
        val noBase = when (val base = written["base"]) {
            null -> true
            is Yaml.Number -> base.value == 0.0
            is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> false
        }
        val term = written["add"]?.let(::items)?.singleOrNull()?.let(::mapping)
        val kindAlone = term?.entries?.singleOrNull() == ("kind" to Yaml.Text(kind))
        return noBase && othersThanBaseAndAdd(written).isEmpty() && kindAlone
    }

    // The bonus of an amount that has nothing else.
    private fun onlyBonus(amount: Yaml?): Yaml.Mapping? =
        amount?.let(::mapping)?.takeIf { it.entries.singleOrNull()?.first == "bonus" }?.get("bonus")?.let(::mapping)

    private fun othersThanBaseAndAdd(bonus: Yaml.Mapping) = bonus.entries.map { it.first } - setOf("base", "add")

    private fun mapping(value: Yaml): Yaml.Mapping? = when (value) {
        is Yaml.Mapping -> value
        is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }

    private fun items(value: Yaml): List<Yaml>? = when (value) {
        is Yaml.Sequence -> value.items
        is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
}
