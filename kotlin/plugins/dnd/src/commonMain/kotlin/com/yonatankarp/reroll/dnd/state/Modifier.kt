package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.dice.RollBonus

/** What an effect changes about the creature it is on, other than giving it a condition. */
sealed interface Modifier {
    /** It regains no Hit Points while the effect lasts. */
    data object NoHealing : Modifier

    /** The next attack roll against it has Advantage, whoever makes it, and ends the effect. */
    data object OpenToTheNextAttack : Modifier

    /** Its checks have Advantage while the effect lasts. */
    data object AdvantageOnChecks : Modifier

    /** Its next attack roll has Advantage, and ends the effect. */
    data object AdvantageOnItsNextAttack : Modifier

    /** Its next attack roll has Disadvantage, and ends the effect. */
    data object DisadvantageOnItsNextAttack : Modifier

    /** Its speed is 10 feet less, however many such effects are on it. */
    data object Slowed : Modifier

    /** It can't move: its speed is 0 while the effect lasts. */
    data object CannotMove : Modifier

    /** Its rolls of one kind add the [bonus]'s dice while the effect lasts. */
    data class Adds(val bonus: RollBonus) : Modifier
}
