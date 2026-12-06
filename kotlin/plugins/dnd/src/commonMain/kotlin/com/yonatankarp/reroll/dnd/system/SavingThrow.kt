package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.d20
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.dice.Dice

/** A saving throw made: whether it [saved], and its roll as the log keeps it (null for one failed without a roll). */
internal class SavingThrow(val saved: Boolean, val rolled: DndEvent.RollReported?)

/**
 * [this] creature's saving throw of [ability] against [dc]: one d20 plus the ability's modifier, the proficiency bonus
 * with a save its character is proficient in, and 2 less for each level of Exhaustion. A Strength or Dexterity save
 * fails without a roll while it is Paralyzed, Petrified, Stunned or Unconscious. A Dexterity save has Advantage while it
 * is Dodging and Disadvantage while it is Restrained.
 */
internal fun Actor.rollSave(ability: Ability, dc: Dc, rulebook: Rulebook, dice: Dice): SavingThrow {
    val physical = ability == Ability.Strength || ability == Ability.Dexterity
    val helpless = has(Condition.Paralyzed) || has(Condition.Petrified) || has(Condition.Stunned) || isUnconscious
    if (physical && helpless) return SavingThrow(saved = false, rolled = null)
    val dexterity = ability == Ability.Dexterity
    val edge = Edge.of(advantage = dexterity && dodging(rulebook), disadvantage = dexterity && has(Condition.Restrained))
    val natural = dice.d20(edge, rerollOnes = false, thirdDie = false).natural
    val build = build
    val bonus = if (build != null) {
        build.abilities[ability].modifier + if (ability in build.savingThrows) build.proficiency else 0
    } else {
        statBlock(rulebook).stats().abilities[ability].modifier
    } - EXHAUSTION_PENALTY * exhaustion.levels
    val rolled = DndEvent.RollReported(id, natural, natural.value + bonus, DndEvent.RollReported.Against.Save(ability, dc))
    return SavingThrow(rolled.success, rolled)
}

private const val EXHAUSTION_PENALTY = 2
