package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What a stat block's passive gives the monster, by its `kind`: Resistance, Vulnerability or Immunity to a type of
 * damage, damage it absorbs, tactics it can take with its Bonus Action, and dice it deals besides on a hit with
 * Advantage. A passive with any piece the rules do not play is left out whole, and each piece told; so is every other
 * kind the content knows of.
 */
internal val MONSTER_PASSIVE: Reads<MonsterTrait> = kinded(
    mapOf(
        "modifier" to {
            val trait = required("modifier", DAMAGE_MODIFIER)
            notPlayedWhenTrue("bloodied", "concentrating")
            notPlayed("armor", "while", "whileAspect")
            trait?.takeIf { allPlayed }
        },
        "absorb" to {
            required("damage", Values.list(Values.oneOf(Words.damageTypes), atLeastOne = true))
                ?.let { MonsterTrait.Absorbs(it.toSet()) }
        },
        "bonusTactics" to {
            val tactics = required("tactics", Values.list(Values.oneOf(TACTICS, setOf("search", "study", "help")), atLeastOne = true))
            notPlayedWhenTrue("half", "safe")
            notPlayed("resource", "whileCondition")
            tactics?.let { MonsterTrait.BonusTactics(it.toSet()) }?.takeIf { allPlayed }
        },
        "extraDamage" to { advantageDamage() },
    ),
    KnownKinds.passives,
)

// Resistance, Vulnerability or Immunity to one type of damage; every other modifier is not played on a stat block yet.
private val DAMAGE_MODIFIER: Reads<MonsterTrait> = kinded(
    mapOf(
        "resistance" to { required("damage", Values.oneOf(Words.damageTypes))?.let(MonsterTrait::Resists) },
        "vulnerability" to { required("damage", Values.oneOf(Words.damageTypes))?.let(MonsterTrait::VulnerableTo) },
        "immunity" to { required("damage", Values.oneOf(Words.damageTypes))?.let(MonsterTrait::ImmuneTo) },
    ),
    KnownKinds.modifiers,
)

// Dice dealt besides on every hit whose attack roll had Advantage; any other extra damage is not played on a stat block.
private fun Keys.advantageDamage(): MonsterTrait? {
    val dice = optional("dice", DICE)
    notPlayed("diceCount", "dieSize", "bonus")
    optional("when", Values.oneOf(mapOf("advantage" to Unit), setOf("advantageOrAlly", "targetHurt", "always", "natural20")))
    notPlayed("with", "type", "types")
    notPlayedWhenTrue("oncePerTurn")
    notPlayed(
        "ownTurn", "firstRound", "while", "against", "only", "whileCondition", "whileAspect", "targetCondition",
        "oneDieOf",
    )
    if (!has("dice") || !has("when")) tellWhole("extraDamage")
    return dice?.let(MonsterTrait::AdvantageDamage)?.takeIf { allPlayed }
}
