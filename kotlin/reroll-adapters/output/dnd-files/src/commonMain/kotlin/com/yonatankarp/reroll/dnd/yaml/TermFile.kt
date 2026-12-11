package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private const val LEAST_TIMES = 2

/**
 * One number a formula adds, by its `kind`: an ability's modifier, the Proficiency Bonus, the levels in a class (whole,
 * or half rounded up, so many times over), a scaling number, or the spell save DC. The character's level, the best of
 * several modifiers or scores, a spellcasting modifier, the Hit Point maximum, the damage dealt and the slot's level
 * are not played yet, nor are half a class's levels rounded down or the spell save DC of a named ability.
 */
internal val TERM: Reads<Formula.Term> = kinded(
    mapOf(
        "abilityMod" to { required("ability", Values.oneOf(Words.abilities))?.let(Formula.Term::AbilityMod) },
        "proficiency" to { Formula.Term.Proficiency },
        "classLevel" to { classLevel() },
        "scaling" to { required("key", SCALING_KEY)?.let(Formula.Term::Scaling) },
        "spellSaveDc" to {
            notPlayed("ability")
            Formula.Term.SpellSaveDc.takeUnless { has("ability") }
        },
    ),
    setOf("level", "bestAbilityMod", "spellMod", "abilityScore", "maxHp", "dealt", "slotLevel"),
)

private fun Keys.classLevel(): Formula.Term? {
    val characterClass = required("class", Values.contentId)
    val half = optional("half", Values.trueOrFalse) ?: false
    val roundUp = optional("roundUp", Values.trueOrFalse)
    val times = optional("times", Values.whole(least = LEAST_TIMES)) ?: 1
    if (roundUp == false) refuse("roundUp", Problem.NotOneOf(listOf("true")))
    val portion = when {
        !half -> Formula.Term.ClassLevel.Portion.Whole
        roundUp == true -> Formula.Term.ClassLevel.Portion.HalfRoundedUp
        else -> null.also { notPlayed("half") }
    }
    return if (characterClass != null && portion != null) Formula.Term.ClassLevel(characterClass, portion, times) else null
}
