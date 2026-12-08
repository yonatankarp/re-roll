package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The amounts and formulas whose meaning a spell plays as a whole: dice alone, as Bless's d4; dice and the spellcasting
 * modifier, as Cure Wounds heals; and a base with the Dexterity modifier, as Mage Armor's Armor Class. Each looks at a
 * value already checked, and says null for any other.
 */
internal object SpellAmounts {
    /** The dice of an amount of dice alone. */
    fun diceAlone(amount: Yaml): DiceExpression? =
        mapping(amount)?.takeIf { it.entries.map { (key, _) -> key } == listOf("dice") }?.let(::dice)

    /** The dice of an amount of dice and a bonus of the spellcasting modifier alone. */
    fun diceAndSpellcastingModifier(amount: Yaml): DiceExpression? = mapping(amount)
        ?.takeIf { it.entries.map { (key, _) -> key }.toSet() == setOf("dice", "bonus") }
        ?.takeIf { AmountShapes.formulaOfTermAlone(it["bonus"], "spellMod") }
        ?.let(::dice)

    /** The base of a formula of a whole base and the Dexterity modifier alone. */
    fun baseAndDexterity(formula: Yaml): Int? {
        val written = mapping(formula)?.takeIf { it.entries.map { (key, _) -> key }.toSet() == setOf("base", "add") }
        val base = when (val number = written?.get("base")) {
            is Yaml.Number -> number.value.takeIf { number.shape == Shape.Number && it % 1.0 == 0.0 }
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        val term = when (val add = written?.get("add")) {
            is Yaml.Sequence -> add.items.singleOrNull()
            null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        val dexterity = term?.let(::mapping)?.entries?.toSet() ==
            setOf("kind" to Yaml.Text("abilityMod"), "ability" to Yaml.Text("dex"))
        return base?.takeIf { dexterity && it <= Int.MAX_VALUE && it >= Int.MIN_VALUE }?.toInt()
    }

    private fun dice(amount: Yaml.Mapping): DiceExpression? = when (val dice = amount["dice"]) {
        is Yaml.Text -> DiceExpression.parse(dice.text)
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }

    private fun mapping(value: Yaml): Yaml.Mapping? = when (value) {
        is Yaml.Mapping -> value
        is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
}
