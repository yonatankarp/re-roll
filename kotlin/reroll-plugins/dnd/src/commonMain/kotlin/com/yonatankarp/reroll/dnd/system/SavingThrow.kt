package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * A saving throw made: whether it [saved], its roll as the log keeps it (null for one failed without a roll), and the
 * use of Legendary Resistance that turned its failure into a success ([spent]), where one did.
 */
internal class SavingThrow(val saved: Boolean, val rolled: DndEvent.RollReported?, val spent: DndEvent.ResourceSpent? = null) {
    /** What the log keeps of it: the roll that failed or succeeded, then the use spent to succeed instead. */
    val events: List<DndEvent> get() = listOfNotNull(rolled, spent)
}

/**
 * [this] creature's saving throw of [ability] against [dc]: one d20 plus the ability's modifier, the proficiency bonus
 * with a save its character is proficient in or its stat block prints, 2 less for each level of Exhaustion, and what effects on it add to its
 * saves, rolled after the d20. A Strength or Dexterity save
 * fails without a roll while it is Paralyzed, Petrified, Stunned or Unconscious. A Dexterity save has Advantage while it
 * is Dodging and Disadvantage while it is Restrained, and adds what its [cover] adds to Armor Class. A save of an ability
 * an effect favours, as Rage does Strength, has Advantage, and so does one made with [advantage]. One made in the light
 * that harms it in [state] has Disadvantage, where its sensitivity says so. A monster with Legendary Resistance that
 * fails, with or without a roll, succeeds instead where what is at [stakes] is worth a use of it ([resisting]); the
 * roll reported stays the one that failed.
 */
internal fun Actor.rollSave(
    ability: Ability,
    dc: Dc,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
    cover: Cover = Cover.None,
    advantage: Boolean = false,
    stakes: Stakes = Stakes.Lasting,
): SavingThrow {
    val physical = ability == Ability.Strength || ability == Ability.Dexterity
    val helpless = has(Condition.Paralyzed) || has(Condition.Petrified) || has(Condition.Stunned) || isUnconscious
    if (physical && helpless) return failed(rolled = null, stakes, rulebook)
    val dexterity = ability == Ability.Dexterity
    val favoured = effects.any { it.modifier == Modifier.AdvantageOnSavesWith(ability) }
    val disadvantage = dexterity && has(Condition.Restrained) || state.hamperedByLight(this, LightSensitivity.Roll.Saves, rulebook)
    val edge = Edge.of(advantage = dexterity && dodging(rulebook) || favoured || advantage, disadvantage = disadvantage)
    val covered = if (dexterity) cover.acBonus else 0
    val (natural, total) = rollD20Test(edge, saveBonus(ability, rulebook) + covered, RollBonus.Roll.SavingThrows, dice)
    val rolled = DndEvent.RollReported(id, natural, total, DndEvent.RollReported.Against.Save(ability, dc))
    return if (rolled.success) SavingThrow(saved = true, rolled) else failed(rolled, stakes, rulebook)
}

// A failed save of [this] creature, [rolled] or not: a success instead where it spends a use of Legendary Resistance.
private fun Actor.failed(rolled: DndEvent.RollReported?, stakes: Stakes, rulebook: Rulebook): SavingThrow {
    val spent = resisting(stakes, rulebook)
    return SavingThrow(saved = spent != null, rolled, spent)
}

/**
 * What [this] creature adds to a saving throw of [ability]: the ability's modifier, the proficiency bonus with a save
 * its character is proficient in or its stat block prints, 2 less for each level of Exhaustion, and what its magic items add to saves.
 */
fun Actor.saveBonus(ability: Ability, rulebook: Rulebook): Int {
    val build = build
    val bonus = if (build != null) {
        build.abilities[ability].modifier + if (ability in build.savingThrows) build.proficiency else 0
    } else {
        statBlock(rulebook).saveModifier(ability)
    }
    return bonus - exhaustion.d20Penalty + itemBonus(Item.Bonus.To.SavingThrows, rulebook)
}
