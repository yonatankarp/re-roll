package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.FakeNumbers
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice

/** A fighter with Strength 16 (+3) and Dexterity 12 (+1). */
val strongFighter = abilityScores(strength = 16, dexterity = 12)

/** A rogue with Strength 10 (+0) and Dexterity 16 (+3). */
val nimbleRogue = abilityScores(strength = 10, dexterity = 16)

/** A ranger with Strength 14 and Dexterity 15: +2 in each. */
val evenRanger = abilityScores(strength = 14, dexterity = 15)

/** A wizard with Strength 8 and Dexterity 8: -1 in each. */
val frailWizard = abilityScores(strength = 8, dexterity = 8)

/**
 * An attack as a test reads it. Its damage is rolled, on a seed of its own each time: [hit] once and [critical] with
 * the dice twice over, each written as the total, a colon and the dice drawn. A flat 1 with a +3 modifier draws no
 * die and reads "4:".
 */
data class AttackRead(
    val ability: Ability,
    val type: DamageType,
    val critical: String,
    val hit: String,
    val proficient: Boolean = true,
    val range: Int = 5,
    val normalRange: Int? = null,
)

/** The attack as its maker, a creature with these [abilities], rolls it. */
fun Weapon.Attack.readBy(abilities: AbilityScores): AttackRead {
    val numbers = FakeNumbers(abilities = abilities)
    fun rolled(seed: String, times: Int): String {
        val dice = SeededDice(RngState.fromSeed(seed))
        val total = damage.amount.roll(numbers, dice, times)
        return "$total:" + dice.rolls.joinToString(",") { "d${it.below}" }
    }
    return AttackRead(ability, damage.type, rolled("roll-0", 2), rolled("roll-1", 1), proficient, range, normalRange)
}

/** A weapon the rules do not list, for a rule no listed weapon shows: [dice] of slashing damage unless told. */
fun aWeapon(
    dice: String,
    vararg properties: Weapon.Property,
    range: Weapon.Range? = null,
    type: DamageType = DamageType.Slashing,
) = Weapon(
    Weapon.Category.Simple,
    Weapon.BaseDamage.Rolled(DiceExpression.of(dice), type),
    properties.toSet(),
    range,
    null,
)

/** A bow the rules do not list, reaching [normal] feet and [long] at a stretch. */
fun aBow(normal: Int, long: Int) =
    aWeapon("1d6", Weapon.Property.Ammunition, range = Weapon.Range(normal, long), type = DamageType.Piercing)

/** A finesse throwing knife the rules do not list, thrown [normal] feet and [long] at a stretch. */
fun aThrowingKnife(normal: Int, long: Int) = aWeapon(
    "1d4", Weapon.Property.Finesse, Weapon.Property.Thrown,
    range = Weapon.Range(normal, long), type = DamageType.Piercing,
)
