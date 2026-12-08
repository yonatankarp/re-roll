package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice

/** Sneak Attack as the rogue has it: two d6 written, and as many as the sneakAttackD6 scaling number says. */
val sneakAttack = Amount(Amount.Rolled(DiceExpression.of("2d6"), ScalingKey.of("sneakAttackD6")), null)

val threeD4 = Amount(Amount.Rolled(DiceExpression.of("3d4"), null), null)

/** A d6 with the Strength modifier added, good or bad. */
val strengthDamage = Amount(
    Amount.Rolled(DiceExpression.of("1d6"), null),
    Formula(0, listOf(Formula.Term.AbilityMod(Ability.Strength)), null),
)

/** A creature with a Strength of 3, a modifier of -4. */
val feebleCreature = FakeNumbers(abilities = abilityScores(strength = 3))

fun aRogueWithSneakAttackDice(dice: Int) = FakeNumbers(scaling = mapOf(ScalingKey.of("sneakAttackD6") to dice))

/** A cleric with a Wisdom of 17, a modifier of +3, whose Divine Spark rolls [dice] dice. */
fun aClericWithSparkDice(dice: Int) =
    FakeNumbers(abilities = abilityScores(wisdom = 17), scaling = mapOf(ScalingKey.of("divineSpark") to dice))

/** What an amount came to on the seeds roll-0 to roll-19 in turn, and the [dice] each of those rolls drew. */
data class OnSeeds(val dice: Int, val totals: List<Int>)

fun Amount.onSeeds(numbers: Numbers, times: Int): OnSeeds {
    val rolls = List(20) { seed ->
        val dice = SeededDice(RngState.fromSeed("roll-$seed"))
        roll(numbers, dice, times) to dice.rolls.size
    }
    return OnSeeds(rolls.map { (_, drawn) -> drawn }.distinct().single(), rolls.map { (total, _) -> total })
}

/** Every die drawn by [roll] on [seed], in order: the die's sides and the face it showed. */
fun drawsOnSeed(seed: String, roll: (SeededDice) -> Unit): List<Pair<Int, Int>> {
    val dice = SeededDice(RngState.fromSeed(seed))
    roll(dice)
    return dice.rolls.map { it.below to it.value + 1 }
}

/** What an amount came to with dice that show the given faces in turn, and the faces it did not roll. */
data class WithFaces(val total: Int, val facesLeft: List<Int>)

fun Amount.withFaces(vararg faces: Int, numbers: Numbers, times: Int): WithFaces {
    val dice = ScriptedDice(faces.toList())
    return WithFaces(roll(numbers, dice, times), dice.left)
}
