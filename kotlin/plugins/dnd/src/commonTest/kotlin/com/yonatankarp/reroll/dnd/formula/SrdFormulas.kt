package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.Formula.Term
import com.yonatankarp.reroll.dnd.formula.Formula.Term.ClassLevel.Portion
import com.yonatankarp.reroll.kernel.content.ContentId

// The formulas and amounts of the shipped srd52 and goblin-ambush YAML (CC-BY) that a level 1 to 3 pregen, an SRD
// weapon or the goblin uses, transcribed by hand, and creatures to work them out for.
object SrdFormulas {
    val fighter = requireNotNull(ContentId.parse("srd52:class/fighter"))
    val cleric = requireNotNull(ContentId.parse("srd52:class/cleric"))
    val wizard = requireNotNull(ContentId.parse("srd52:class/wizard"))
    val rogue = requireNotNull(ContentId.parse("srd52:class/rogue"))

    val secondWindUses = Formula(0, listOf(Term.Scaling(ScalingKey.of("secondWind"))), null)
    val secondWindBonus = Formula(0, listOf(Term.ClassLevel(fighter, Portion.Whole, 1)), null)
    val actionSurgeUses = Formula(0, listOf(Term.Scaling(ScalingKey.of("actionSurge"))), null)
    val divineOrderBonus = Formula(0, listOf(Term.AbilityMod(Ability.Wisdom)), 1)
    val channelDivinityUses = Formula(0, listOf(Term.Scaling(ScalingKey.of("channelDivinity"))), null)
    val channelDivinityDc = Formula(0, listOf(Term.SpellSaveDc), null)
    val divineSparkBonus = Formula(0, listOf(Term.AbilityMod(Ability.Wisdom)), null)
    val preserveLifeBonus = Formula(0, listOf(Term.ClassLevel(cleric, Portion.Whole, 5)), null)
    val arcaneRecoveryLevels = Formula(0, listOf(Term.ClassLevel(wizard, Portion.HalfRoundedUp, 1)), null)
    val defenseBonus = Formula(1, emptyList(), null)
    val alertBonus = Formula(0, listOf(Term.Proficiency), null)
    val goblinBonus = Formula(2, emptyList(), null)

    val secondWind = Amount(Amount.Rolled(DiceExpression.of("1d10"), null), secondWindBonus)
    val divineSpark = Amount(Amount.Rolled(DiceExpression.of("1d8"), ScalingKey.of("divineSpark")), divineSparkBonus)
    val goblinScimitar = Amount(Amount.Rolled(DiceExpression.of("1d6"), null), goblinBonus)
    val preserveLife = Amount(null, preserveLifeBonus)
    val divineOrder = Amount(null, divineOrderBonus)
    val defense = Amount(null, defenseBonus)

    // The pregens at level 3, roughly: what each formula above reads of them.
    val fighter3 = FakeNumbers(
        abilities = abilityScores(17, 13, 15, 8, 12, 10),
        proficiency = 2,
        spellSaveDc = 10,
        classLevels = mapOf(fighter to 3),
        scaling = mapOf(
            ScalingKey.of("secondWind") to 2,
            ScalingKey.of("weaponMastery") to 3,
            ScalingKey.of("actionSurge") to 1,
        ),
    )
    val cleric3 = FakeNumbers(
        abilities = abilityScores(13, 10, 15, 8, 17, 13),
        proficiency = 2,
        spellSaveDc = 13,
        classLevels = mapOf(cleric to 3),
        scaling = mapOf(ScalingKey.of("channelDivinity") to 2, ScalingKey.of("divineSpark") to 1),
    )
    val wizard3 = FakeNumbers(
        abilities = abilityScores(8, 14, 14, 17, 12, 10),
        proficiency = 2,
        spellSaveDc = 13,
        classLevels = mapOf(wizard to 3),
    )
}
