package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.kernel.content.ContentId

/** Damage as a stat block prints it: dice, a flat bonus, or both. */
fun printed(dice: String?, bonus: Int?, type: DamageType) = Damage(
    Amount(dice?.let { Amount.Rolled(DiceExpression.of(it), null) }, bonus?.let { Formula(it, emptyList(), null) }),
    type,
)

fun monsterId(text: String) = Monster.Id(requireNotNull(ContentId.parse(text)))

// The stat blocks of the shipped srd52 and goblin-ambush YAML (CC-BY) that D8 plays, transcribed by hand: the numbers
// and attacks only (passives, speeds, size, type and the rest arrive with the slices that read them).
object SrdMonsters {
    val goblinWarrior = Monster(
        monsterId("srd52:monster/goblin-warrior"), 15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2,
        listOf(
            Attack(4, listOf(printed("1d6", 2, DamageType.Slashing))),
            Attack(4, listOf(printed("1d6", 2, DamageType.Piercing))),
        ),
    )
    val goblinChief = Monster(
        monsterId("goblin-ambush:monster/chief"), 15, 15, abilityScores(10, 15, 10, 10, 8, 10), 2,
        listOf(Attack(4, listOf(printed("1d6", 2, DamageType.Slashing)))),
    )
    val commoner = Monster(
        monsterId("srd52:monster/commoner"), 10, 4, abilityScores(10, 10, 10, 10, 10, 10), 2,
        listOf(Attack(2, listOf(printed("1d4", null, DamageType.Bludgeoning)))),
    )
    val apparatusOfTheCrab = Monster(
        monsterId("srd52:monster/apparatus-of-the-crab"), 20, 200, abilityScores(10, 10, 10, 10, 10, 10), 0,
        listOf(Attack(8, listOf(printed("2d6", null, DamageType.Bludgeoning)))),
    )
    val avatarOfDeath = Monster(
        monsterId("srd52:monster/avatar-of-death"), 20, 50, abilityScores(16, 16, 16, 16, 16, 16), 3,
        listOf(
            Attack(30, listOf(printed("1d8", 3, DamageType.Slashing), printed("1d8", null, DamageType.Necrotic))),
        ),
    )
    val giantFly = Monster(
        monsterId("srd52:monster/giant-fly"), 11, 19, abilityScores(14, 13, 13, 2, 10, 3), 2, emptyList(),
    )
}
