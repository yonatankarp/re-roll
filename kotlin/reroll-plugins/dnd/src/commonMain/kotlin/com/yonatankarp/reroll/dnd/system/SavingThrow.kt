package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.dice.d20
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.dice.Dice

/** A saving throw made: whether it [saved], and its roll as the log keeps it (null for one failed without a roll). */
internal class SavingThrow(val saved: Boolean, val rolled: DndEvent.RollReported?)

/**
 * [this] creature's saving throw of [ability] against [dc]: one d20 plus the ability's modifier, the proficiency bonus
 * with a save its character is proficient in, 2 less for each level of Exhaustion, and what effects on it add to its
 * saves, rolled after the d20. A Strength or Dexterity save
 * fails without a roll while it is Paralyzed, Petrified, Stunned or Unconscious. A Dexterity save has Advantage while it
 * is Dodging and Disadvantage while it is Restrained, and adds what its [cover] adds to Armor Class. A save of an ability
 * an effect favours, as Rage does Strength, has Advantage, and so does one made with [advantage].
 */
internal fun Actor.rollSave(
    ability: Ability,
    dc: Dc,
    rulebook: Rulebook,
    dice: Dice,
    cover: Cover = Cover.None,
    advantage: Boolean = false,
): SavingThrow {
    val physical = ability == Ability.Strength || ability == Ability.Dexterity
    val helpless = has(Condition.Paralyzed) || has(Condition.Petrified) || has(Condition.Stunned) || isUnconscious
    if (physical && helpless) return SavingThrow(saved = false, rolled = null)
    val dexterity = ability == Ability.Dexterity
    val favoured = effects.any { it.modifier == Modifier.AdvantageOnSavesWith(ability) }
    val edge = Edge.of(advantage = dexterity && dodging(rulebook) || favoured || advantage, disadvantage = dexterity && has(Condition.Restrained))
    val natural = dice.d20(edge, rerollOnes = false, thirdDie = false).natural
    val covered = if (dexterity) cover.acBonus else 0
    val total = natural.value + saveBonus(ability, rulebook) + rolledBonus(RollBonus.Roll.SavingThrows, dice) + covered
    val rolled = DndEvent.RollReported(id, natural, total, DndEvent.RollReported.Against.Save(ability, dc))
    return SavingThrow(rolled.success, rolled)
}

/**
 * What [this] creature adds to a saving throw of [ability]: the ability's modifier, the proficiency bonus with a save
 * its character is proficient in, 2 less for each level of Exhaustion, and what its magic items add to saves.
 */
fun Actor.saveBonus(ability: Ability, rulebook: Rulebook): Int {
    val build = build
    val bonus = if (build != null) {
        build.abilities[ability].modifier + if (ability in build.savingThrows) build.proficiency else 0
    } else {
        statBlock(rulebook).stats().abilities[ability].modifier
    }
    return bonus - EXHAUSTION_PENALTY * exhaustion.levels + itemBonus(Item.Bonus.To.SavingThrows, rulebook)
}

private const val EXHAUSTION_PENALTY = 2
