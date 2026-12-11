package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * What the effects on [this] creature add to a roll of the kind [roll], rolled now: each one's dice, in the order the
 * effects came, though only once for each source, as two casters' Bless add one d4 between them.
 */
internal fun Actor.rolledBonus(roll: RollBonus.Roll, dice: Dice): Int = effects
    .mapNotNull { effect -> bonusOf(effect)?.takeIf { it.to == roll }?.let { effect.source to it } }
    .distinctBy { (source, _) -> source }
    .sumOf { (_, bonus) -> bonus.dice.roll(dice, times = 1) }

private fun bonusOf(effect: ActiveEffect): RollBonus? = when (val what = effect.what) {
    is ActiveEffect.What.Changes -> when (val modifier = what.modifier) {
        is Modifier.Adds -> modifier.bonus
        Modifier.NoHealing, Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack,
        Modifier.NoOpportunityAttacks, Modifier.DisadvantageOnItsNextAttack, Modifier.Slowed, Modifier.CannotMove, Modifier.Halted, is Modifier.ArmorClassBase,
        is Modifier.ArmorClassBonus, is Modifier.MaxHpBonus, is Modifier.DamageAtTurnEnd, is Modifier.Resists, is Modifier.Marked,
        is Modifier.DamageBonus, is Modifier.AdvantageOnChecksWith, is Modifier.AdvantageOnSavesWith, Modifier.NoSpells, is Modifier.AdvantageOnSpellAttacksOf, is Modifier.SpellSaveDcBonusFor,
        -> null
    }
    is ActiveEffect.What.Has, is ActiveEffect.What.Took, is ActiveEffect.What.Hidden -> null
}
