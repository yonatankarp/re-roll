package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What a stat block's passive gives the monster, by its `kind`: Resistance, Vulnerability or Immunity to a type of
 * damage, a Resistance or Immunity maybe only against nonmagical attacks, damage it absorbs, Immunity to a condition or to Exhaustion, tactics it can take with its Bonus Action, and dice it deals
 * besides on a hit with Advantage, Disadvantage on rolls in the light that harms it, Advantage on saves against spells (Magic Resistance), moving through other creatures' spaces, and Advantage on attack rolls against a creature an ally stands beside (Pack Tactics), a save against dropping to 0 Hit Points (Undead Fortitude), and Hit Points regained as each turn starts but the one after damage of a type that stops it (Regeneration). An immunity held only while the monster is Bloodied is told and left out. A passive with any piece the rules do not play is left out whole, and each piece told; so is every other
 * kind the content knows of.
 */
internal val MONSTER_PASSIVE: Reads<MonsterTrait> = kinded(
    mapOf(
        "modifier" to {
            val trait = required("modifier", DAMAGE_MODIFIER)
            notPlayedWhenTrue(*KnownKeys.passiveModifierWhenTrue)
            notPlayed(*KnownKeys.passiveModifier)
            trait?.takeIf { allPlayed }
        },
        "absorb" to {
            required("damage", Values.list(Values.oneOf(Words.damageTypes), atLeastOne = true))
                ?.let { MonsterTrait.Absorbs(it.toSet()) }
        },
        "conditionImmunity" to {
            val condition = required("condition", Values.oneOf(Words.conditions))
            notPlayedWhenTrue("bloodied")
            condition?.let(MonsterTrait::ImmuneToCondition)?.takeIf { allPlayed }
        },
        "noExhaustion" to { MonsterTrait.ImmuneToExhaustion },
        "magicResistance" to { MonsterTrait.MagicResistance },
        "packTactics" to { MonsterTrait.PackTactics },
        // Undead Fortitude as printed spares only Radiant damage; another type spared instead is told.
        "undeadFortitude" to {
            notPlayed("except")
            MonsterTrait.UndeadFortitude.takeIf { allPlayed }
        },
        // Regeneration that ends a condition too, or that works only while Bloodied, is told.
        "regeneration" to {
            val hp = required("hp", Values.whole(least = 1))
            val stoppedBy = optional("stoppedBy", Values.list(Values.oneOf(Words.damageTypes))).orEmpty().toSet()
            notPlayedWhenTrue("cures", "bloodied")
            hp?.let { MonsterTrait.Regenerates(Monster.Regeneration(it, stoppedBy)) }?.takeIf { allPlayed }
        },
        "bonusTactics" to { tactics()?.let(MonsterTrait::BonusTactics) },
        "extraDamage" to { advantageDamage() },
        "lightSensitive" to { lightSensitivity()?.let(MonsterTrait::LightSensitive) },
        "moveThrough" to { passage()?.let(MonsterTrait::MovesThrough) },
    ),
    KnownKinds.passives,
)

// Resistance, Vulnerability or Immunity to one type of damage; every other modifier is not played on a stat block yet.
// A Resistance or Immunity may hold only against nonmagical attacks (`nonmagical`).
// shortcut: an exception printed for silvered or adamantine weapons is not written, so such a weapon's nonmagical attack
// is resisted like any; no weapon can be silvered or adamantine yet, upgrade when one can.
private val DAMAGE_MODIFIER: Reads<MonsterTrait> = kinded(
    mapOf(
        "resistance" to {
            val nonmagical = optional("nonmagical", Values.trueOrFalse) == true
            required("damage", Values.oneOf(Words.damageTypes))?.let { MonsterTrait.Resists(it, nonmagical) }
        },
        "vulnerability" to { required("damage", Values.oneOf(Words.damageTypes))?.let(MonsterTrait::VulnerableTo) },
        "immunity" to {
            val nonmagical = optional("nonmagical", Values.trueOrFalse) == true
            required("damage", Values.oneOf(Words.damageTypes))?.let { MonsterTrait.ImmuneTo(it, nonmagical) }
        },
    ),
    KnownKinds.modifiers,
)

// Dice dealt besides on every hit whose attack roll had Advantage; any other extra damage is not played on a stat block.
private fun Keys.advantageDamage(): MonsterTrait? {
    val dice = optional("dice", DICE)
    notPlayed(*KnownKeys.extraDamageRolled)
    optional("when", Values.oneOf(mapOf("advantage" to Unit), setOf("advantageOrAlly", "targetHurt", "always", "natural20")))
    notPlayed(*KnownKeys.extraDamage)
    notPlayedWhenTrue("oncePerTurn")
    if (!has("dice") || !has("when")) tellWhole("extraDamage")
    return dice?.let(MonsterTrait::AdvantageDamage)?.takeIf { allPlayed }
}
