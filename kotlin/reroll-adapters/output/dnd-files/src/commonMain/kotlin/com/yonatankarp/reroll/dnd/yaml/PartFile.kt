package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// What a bonus is added to, of those a spell's effects play.
private enum class AddedTo { Attacks, Saves, ArmorClass, MaxHp }

private val ADDED_TO = mapOf(
    "attacks" to AddedTo.Attacks,
    "saves" to AddedTo.Saves,
    "ac" to AddedTo.ArmorClass,
    "maxHp" to AddedTo.MaxHp,
)

/**
 * One effect of a spell landing without a roll, by its `kind`, as far as the rules read it: a `modifier` of a bonus or
 * a base Armor Class, a `heal` or a `cure`. Any other kind, and an effect with a piece not played in what it gives, is
 * told and does not play.
 */
internal val PART: Reads<Part> = kinded(
    mapOf(
        "modifier" to { modifierEffect(GIVEN) },
        "heal" to { heal() },
        "cure" to { cure() },
    ),
    KnownKinds.effects,
)

private val GIVEN: Reads<(Lasts) -> Part?> = kinded(
    mapOf(
        "bonus" to { bonus() },
        "acFormula" to { baseArmor() },
        "hitDamage" to { mark() },
    ),
    KnownKinds.modifiers,
)

// A bonus of dice to attack rolls or saves, or a flat one to Armor Class or the Hit Point maximum.
private fun Keys.bonus(): ((Lasts) -> Part?)? {
    val to = required("to", Values.oneOf(ADDED_TO, setOf("checks", "speed", "initiative", "attacksAgainst", "spellDc")))
    val amount = required("amount", Values.checked(AMOUNT))
    val other = tells {
        notPlayed("skill", "tool", "ability", "modes", "armor")
        notPlayedWhenTrue("once", "subtract", "melee", "ranged", "weapon", "concentration")
    }
    val given = if (to != null && amount != null) givenOf(to, amount) ?: tellAt("amount", "amount") else null
    return given?.takeIf { !other }?.let { modifier -> { lasts -> Part.Lasting(modifier, lasts) } }
}

private fun givenOf(to: AddedTo, amount: Yaml): Given? = when (to) {
    AddedTo.Attacks -> SpellAmounts.diceAlone(amount)?.let { Given.Roll(RollBonus(RollBonus.Roll.AttackRolls, it)) }
    AddedTo.Saves -> SpellAmounts.diceAlone(amount)?.let { Given.Roll(RollBonus(RollBonus.Roll.SavingThrows, it)) }
    AddedTo.ArmorClass -> AmountShapes.flat(amount)?.let(Given::ArmorBonus)
    AddedTo.MaxHp -> AmountShapes.flat(amount)?.let(Given::MaxHp)
}

// A base Armor Class and the Dexterity modifier, while wearing no armour.
private fun Keys.baseArmor(): ((Lasts) -> Part?)? {
    val formula = required("formula", Values.checked(FORMULA))
    val unarmored = optional("unarmored", Values.trueOrFalse) == true
    val other = tells { notPlayedWhenTrue("noShield") }
    val base = formula?.let { SpellAmounts.baseAndDexterity(it) ?: tellAt("formula", "formula") }
    if (formula != null && !unarmored) tellWhole("acFormula")
    return base?.takeIf { unarmored && !other }?.let { { lasts -> Part.Lasting(Given.BaseArmor(it), lasts) } }
}

// Dice of one type the caster's hits on the bearer deal more, as a mark. Dealt by anyone else, or only on some hits, is
// told.
private fun Keys.mark(): ((Lasts) -> Part?)? {
    val dealtBy = required("dealtBy", Values.oneOf(mapOf("caster" to Unit), setOf("bearer", "side")))
    val damage = required("damage", DICE_DAMAGE)
    val other = tells {
        notPlayed("types", "within", "retype")
        notPlayedWhenTrue("weaponOnly", "melee", "ammunition", "unarmed", "oncePerTurn", "once")
    }
    val given = damage?.takeIf { dealtBy != null && !other }?.let { Given.Mark(it.dice, it.type) }
    return given?.let { modifier -> { lasts -> Part.Lasting(modifier, lasts) } }
}

// Hit Points regained: dice and the spellcasting modifier, or a flat number. Healing to the full maximum is told, and its
// amount, which it does not use and may leave empty, is left unchecked.
private fun Keys.heal(): Part? {
    val full = tells { notPlayedWhenTrue("full") }
    val amount = if (full) null.also { notPlayed("amount") } else required("amount", Values.checked(AMOUNT))
    val other = tells {
        notPlayed("creatureTypes", "perSlot", "pool")
        notPlayedWhenTrue("divided", "half", "halfMax")
    }
    val healed = amount?.let {
        SpellAmounts.diceAndSpellcastingModifier(it)?.let(Part::Heal)
            ?: AmountShapes.flat(it)?.let(Part::FlatHeal)
            ?: tellAt("amount", "amount")
    }
    return healed?.takeIf { !other }
}

// One condition ended or more; whatever else it ends besides is told and left off.
private fun Keys.cure(): Part? {
    val conditions = required("conditions", Values.list(Values.oneOf(Words.conditions), atLeastOne = true))
    notPlayedWhenTrue("exhaustion", "curse", "maxHp", "befuddled", "disease")
    val other = tells { notPlayed("pool") }
    return conditions?.takeIf { !other }?.let { Part.Cure(it.toSet()) }
}
