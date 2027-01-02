package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.dnd.ability.Skill

/**
 * [dice] rolled and added to every d20 roll of a kind ([to]), as Bless adds a d4 to attack rolls and saving throws; or,
 * where it [subtracts], taken off it, as Bane takes a d4 off them. One added to ability checks adds only to those made
 * with its [skill], as Guidance's does.
 */
data class RollBonus(val to: Roll, val dice: DiceExpression, val subtracts: Boolean = false, val skill: Skill? = null) {
    init {
        require((to == Roll.Checks) == (skill != null)) { "A bonus to checks names its skill, and no other does" }
    }

    /** The kinds of d20 roll a bonus can add to. */
    enum class Roll { AttackRolls, SavingThrows, Checks }
}
