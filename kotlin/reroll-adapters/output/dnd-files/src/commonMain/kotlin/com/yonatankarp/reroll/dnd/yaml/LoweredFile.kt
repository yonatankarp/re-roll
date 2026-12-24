package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** Dice a failed save takes off the creature's rolls of one kind ([bonus], which subtracts), held with Concentration. */
internal class Lowered(val bonus: RollBonus) : Failure

private val LOWERED_ROLLS = mapOf("attacks" to RollBonus.Roll.AttackRolls, "saves" to RollBonus.Roll.SavingThrows)

/**
 * A failed save's `modifier` effect as the rules play it: a `bonus` of dice alone that subtracts from the creature's
 * attack rolls or saves, as Bane's, for as long as its caster keeps Concentration. A bonus the failure adds, one to any
 * other roll or number, any other modifier and every other key of one are told, and the failure does not play.
 */
internal fun Keys.lowered(): Lowered? = modifierEffect(LOWERING)

private val LOWERING: Reads<(Lasts) -> Lowered?> = kinded(mapOf("bonus" to { lowering() }), KnownKinds.modifiers)

private fun Keys.lowering(): ((Lasts) -> Lowered?)? {
    val to = required(
        "to",
        Values.oneOf(LOWERED_ROLLS, setOf("checks", "speed", "initiative", "attacksAgainst", "spellDc", "ac", "maxHp")),
    )
    val amount = required("amount", Values.checked(AMOUNT))
    val subtracts = optional("subtract", Values.trueOrFalse) == true
    val other = tells {
        notPlayed(*KnownKeys.bonusModifier)
        notPlayedWhenTrue(*KnownKeys.bonusModifierWhenTrue.without("subtract"))
    }
    if (to != null && !subtracts) tellWhole("bonus")
    val dice = amount?.let { SpellAmounts.diceAlone(it) ?: tellAt("amount", "amount") }
    val bonus = if (to != null && dice != null && subtracts && !other) RollBonus(to, dice, subtracts = true) else null
    return bonus?.let { lowered -> { lasts -> Lowered(lowered).takeIf { lasts is Lasts.Concentration } } }
}
