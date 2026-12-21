package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** Damage of dice alone, as a spell deals it: [dice] of one [type], or of whichever of [types] its caster picks. */
internal class DiceDamage(val dice: DiceExpression, val type: DamageType, val types: List<DamageType> = emptyList())

/**
 * Damage written as dice alone, of its type. A bonus, any other way of rolling, and a type picked or changed are told,
 * and the damage does not play.
 */
internal val DICE_DAMAGE: Reads<DiceDamage> = Keys.map {
    val dice = required("amount", DICE_ALONE)
    val type = required("type", Values.oneOf(Words.damageTypes))
    val other = tells { notPlayed(*KnownKeys.damage) }
    if (dice != null && type != null && !other) DiceDamage(dice, type) else null
}

/**
 * A spell attack's damage, written as dice alone, of its type, or of one of the `types` its caster picks, each written
 * once. Any other piece is told as [DICE_DAMAGE] tells it, and the damage does not play.
 */
internal val ATTACK_DAMAGE: Reads<DiceDamage> = Keys.map {
    val dice = required("amount", DICE_ALONE)
    val type = required("type", Values.oneOf(Words.damageTypes))
    val types = optional("types", Values.list(Values.oneOf(Words.damageTypes), atLeastOne = true)).orEmpty()
    val other = tells { notPlayed(*KnownKeys.damage.filter { it != "types" }.toTypedArray()) }
    if (types.distinct() != types) tellAt("types", "types")
    if (dice != null && type != null && !other && types.distinct() == types) DiceDamage(dice, type, types) else null
}

/** An amount of dice alone, as `{ dice: 1d10 }`; each other key of it is told. */
internal val DICE_ALONE: Reads<DiceExpression> = { value, at, found ->
    when (val amount = Values.checked(AMOUNT)(value, at, found)) {
        is Yaml.Mapping -> {
            val others = amount.entries.filter { it.first != "dice" }
            others.forEach { (key, _) -> found.notPlayed += NotPlayedYet("$at.$key", key) }
            amount["dice"]?.takeIf { others.isEmpty() }?.let { DICE(it, "$at.dice", found) }
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
}
