package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * What the effects on [this] creature add to a roll of the kind [roll], rolled now: each one's dice, in the order the
 * effects came, though only once for each source, as two casters' Bless add one d4 between them; a bonus that
 * subtracts, as Bane's, takes its dice off instead. Of those added to checks, only the ones with the check's [skill].
 */
internal fun Actor.rolledBonus(roll: RollBonus.Roll, dice: Dice, skill: Skill? = null): Int = effects
    .mapNotNull { effect -> bonusOf(effect)?.takeIf { it.to == roll && it.skill == skill }?.let { effect.source to it } }
    .distinctBy { (source, _) -> source }
    .sumOf { (_, bonus) -> bonus.dice.roll(dice, times = 1).let { if (bonus.subtracts) -it else it } }

private fun bonusOf(effect: ActiveEffect): RollBonus? = when (val what = effect.what) {
    is ActiveEffect.What.Changes -> what.modifier.summary.rolls
    is ActiveEffect.What.Has, is ActiveEffect.What.Took, is ActiveEffect.What.Hidden, ActiveEffect.What.HoldingBreath,
    ActiveEffect.What.Suffocated,
    -> null
}
