package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic

/** A level 1 heal of up to five allies, too long to cast in a fight, so it is cast only between fights. */
val A_LONG_PRAYER = Spell(
    spellId("long-prayer"), Spell.Level.of(1), 30,
    Automatic.Gives(Spell.Side.Allies, Spell.Targets.Creatures(5), Automatic.Healing(DiceExpression.of("2d8"), DiceExpression.of("1d8"))),
    onlyBetweenFights = true,
)
