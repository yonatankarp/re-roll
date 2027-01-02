package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// What a bonus is added to, of those a spell's effects play.
private enum class AddedTo { Attacks, Saves, Checks, ArmorClass, MaxHp }

private val ADDED_TO = mapOf(
    "attacks" to AddedTo.Attacks,
    "saves" to AddedTo.Saves,
    "checks" to AddedTo.Checks,
    "ac" to AddedTo.ArmorClass,
    "maxHp" to AddedTo.MaxHp,
)

/**
 * One effect of a spell landing without a roll, by its `kind`, as far as the rules read it: a `modifier` of a bonus, a
 * base Armor Class, extra damage on hits or Disadvantage on one ability's checks, given under the `option` its caster
 * picks it by or under none, a bonus to checks with the skill its caster picks (`pick`), a `heal`, a `cure`, a `zone` of light or darkness ([glowing]) or `stabilize`, the dying made Stable. Any other kind, and an effect with a piece not played in what it
 * gives, is told and does not play.
 */
internal val PART: Reads<Part> = kinded(
    mapOf(
        "modifier" to { optioned() },
        "heal" to { heal() },
        "cure" to { cure() },
        "zone" to { glowing() },
        "stabilize" to { Part.Stabilize },
    ),
    KnownKinds.effects,
)

private val GIVEN: Reads<(Lasts) -> Part?> = kinded(
    mapOf(
        "bonus" to { bonus() },
        "acFormula" to { baseArmor() },
        "hitDamage" to { hitDamage() },
        "disadvantage" to { hindrance() },
    ),
    KnownKinds.modifiers,
)

// A modifier effect, and the option its caster picks it by, if any, or the skills its caster picks from for a bonus to
// checks. Anything else picked is told, and the effect does not play.
private fun Keys.optioned(): Part? {
    val option = optional("option", Values.words)
    val part = modifierEffect(GIVEN, "option", "pick")
    if (part is Part.Guides) return guiding(part, option)
    if (tells { notPlayed("pick") }) return null
    return when (part) {
        is Part.Lasting -> Part.Lasting(part.modifier, part.lasts, option)
        is Part.Guides, is Part.Heal, is Part.FlatHeal, is Part.Cure, is Part.Glows, Part.Stabilize, null -> part
    }
}

// A bonus to checks with one of the skills listed. One on every check, or under an option, is told.
private fun Keys.guiding(part: Part.Guides, option: String?): Part? {
    if (!has("pick")) return tellAt("modifier", "modifier")
    val skills = required("pick", Values.list(Values.oneOf(Words.skills), atLeastOne = true)) ?: return null
    if (option != null) return tellAt("option", "option")
    return if (skills.distinct() == skills) Part.Guides(part.dice, part.lasts, skills) else tellAt("pick", "pick")
}

// A bonus of dice to attack rolls, saves or checks, or a flat one to Armor Class or the Hit Point maximum.
private fun Keys.bonus(): ((Lasts) -> Part?)? {
    val to = required("to", Values.oneOf(ADDED_TO, setOf("speed", "initiative", "attacksAgainst", "spellDc")))
    val amount = required("amount", Values.checked(AMOUNT))
    val other = tells {
        notPlayed(*KnownKeys.bonusModifier)
        notPlayedWhenTrue(*KnownKeys.bonusModifierWhenTrue)
    }
    val given = if (to != null && amount != null) givenOf(to, amount) ?: tellAt("amount", "amount") else null
    return given?.takeIf { !other }
}

private fun givenOf(to: AddedTo, amount: Yaml): ((Lasts) -> Part)? = when (to) {
    AddedTo.Attacks -> SpellAmounts.diceAlone(amount)?.let { lasting(Given.Roll(RollBonus(RollBonus.Roll.AttackRolls, it))) }
    AddedTo.Saves -> SpellAmounts.diceAlone(amount)?.let { lasting(Given.Roll(RollBonus(RollBonus.Roll.SavingThrows, it))) }
    AddedTo.Checks -> SpellAmounts.diceAlone(amount)?.let { dice -> { lasts -> Part.Guides(dice, lasts) } }
    AddedTo.ArmorClass -> AmountShapes.flat(amount)?.let { lasting(Given.ArmorBonus(it)) }
    AddedTo.MaxHp -> AmountShapes.flat(amount)?.let { lasting(Given.MaxHp(it)) }
}

private fun lasting(modifier: Given): (Lasts) -> Part = { lasts -> Part.Lasting(modifier, lasts) }

// A base Armor Class and the Dexterity modifier, while wearing no armour.
private fun Keys.baseArmor(): ((Lasts) -> Part?)? {
    val formula = required("formula", Values.checked(FORMULA))
    val unarmored = optional("unarmored", Values.trueOrFalse) == true
    val other = tells { notPlayedWhenTrue("noShield") }
    val base = formula?.let { SpellAmounts.baseAndDexterity(it) ?: tellAt("formula", "formula") }
    if (formula != null && !unarmored) tellWhole("acFormula")
    return base?.takeIf { unarmored && !other }?.let { { lasts -> Part.Lasting(Given.BaseArmor(it), lasts) } }
}

// Who deals the extra damage of hits: the caster on the bearer, or the bearer itself.
private enum class DealtBy { Caster, Bearer }

// Dice of one type the caster's hits on the bearer deal more, as a mark; or the bearer's own weapon hits, as a favor.
// Dealt by the bearer's side, a favor on every hit, a mark only on weapon hits, or only on some hits, is told.
private fun Keys.hitDamage(): ((Lasts) -> Part?)? {
    val dealtBy = required("dealtBy", Values.oneOf(mapOf("caster" to DealtBy.Caster, "bearer" to DealtBy.Bearer), setOf("side")))
    val damage = required("damage", DICE_DAMAGE)
    val weaponOnly = optional("weaponOnly", Values.trueOrFalse) == true
    val other = tells {
        notPlayed("types", "within", "retype", "uses")
        notPlayedWhenTrue("melee", "ammunition", "unarmed", "oncePerTurn", "once")
    }
    val fits = when (dealtBy) {
        DealtBy.Caster -> !weaponOnly
        DealtBy.Bearer -> weaponOnly
        null -> true
    }
    if (!fits) tellAt("weaponOnly", "weaponOnly")
    val given = damage?.takeIf { fits && !other }?.let { dealt ->
        when (dealtBy) {
            DealtBy.Caster -> Given.Mark(dealt.dice, dealt.type)
            DealtBy.Bearer -> Given.Favor(dealt.dice, dealt.type)
            null -> null
        }
    }
    return given?.let { modifier -> { lasts -> Part.Lasting(modifier, lasts) } }
}

// Disadvantage on the checks of one ability, and nothing else.
private fun Keys.hindrance(): ((Lasts) -> Part?)? {
    val on = required("on", Values.oneOf(mapOf("checks" to Unit), setOf("attacks", "attacksAgainst", "saves")))
    val ability = optional("ability", Values.oneOf(Words.abilities))
    val other = tells {
        notPlayed("attackers", "skills", "except")
        notPlayedWhenTrue("once", "spells", "casterOnly", "ranged", "spellAttacks", "weapon", "concentration", "casterSpells", "opportunity")
    }
    if (on != null && !has("ability")) tellWhole("disadvantage")
    val given = ability?.takeIf { on != null && !other }?.let(Given::Hindrance)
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
