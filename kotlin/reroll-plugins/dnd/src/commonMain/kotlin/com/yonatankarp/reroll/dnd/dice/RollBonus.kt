package com.yonatankarp.reroll.dnd.dice

/** [dice] rolled and added to every d20 roll of a kind ([to]), as Bless adds a d4 to attack rolls and saving throws. */
data class RollBonus(val to: Roll, val dice: DiceExpression) {
    /** The kinds of d20 roll a bonus can add to. */
    enum class Roll { AttackRolls, SavingThrows }
}
