package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.dnd.monster.Monster

/** What a stat block's passive gives the monster, as far as the rules play it. */
internal sealed interface MonsterTrait {
    /** Resistance to one type of damage, or to it only from nonmagical attacks ([nonmagicalOnly]). */
    data class Resists(val type: DamageType, val nonmagicalOnly: Boolean) : MonsterTrait

    /** Vulnerability to one type of damage. */
    data class VulnerableTo(val type: DamageType) : MonsterTrait

    /** Immunity to one type of damage, or to it only from nonmagical attacks ([nonmagicalOnly]). */
    data class ImmuneTo(val type: DamageType, val nonmagicalOnly: Boolean) : MonsterTrait

    /** Damage of these types heals it rather than hurts it. */
    data class Absorbs(val types: Set<DamageType>) : MonsterTrait

    /** Tactics it can take with its Bonus Action. */
    data class BonusTactics(val tactics: Set<Tactic>) : MonsterTrait

    /** Immunity to a condition. */
    data class ImmuneToCondition(val condition: Condition) : MonsterTrait

    /** Disadvantage on some rolls while in the light that harms it. */
    data class LightSensitive(val sensitivity: LightSensitivity) : MonsterTrait

    /** Immunity to Exhaustion. */
    data object ImmuneToExhaustion : MonsterTrait

    /** Advantage on saving throws against spells. */
    data object MagicResistance : MonsterTrait

    /** Advantage on attack rolls against a creature one of its allies stands beside. */
    data object PackTactics : MonsterTrait

    /** Dice its hits deal besides when the attack roll had Advantage. */
    data class AdvantageDamage(val dice: DiceExpression) : MonsterTrait

    /** A Constitution save against damage that drops it to 0 Hit Points, to drop to 1 instead, as a zombie's Undead Fortitude. */
    data object UndeadFortitude : MonsterTrait

    /** The Hit Points it regains as each of its turns starts while it has at least 1 Hit Point, as an oni's or a troll's Regeneration. */
    data class Regenerates(val regeneration: Monster.Regeneration) : MonsterTrait

    /** Moving through other creatures' spaces, as an air elemental's Air Form. */
    data class MovesThrough(val passage: Passage) : MonsterTrait
}
