package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.health.DeathSave
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * This dying creature's Death Saving Throw: a d20 (two, the higher kept and the lower set aside, with [advantage]), what the magic items it has
 * at hand add to every save ([rulebook]), 2 less for each level of Exhaustion, the best aura of saves it stands in, in
 * [state] ([auraBonus]), and what effects on it add to its saves, rolled after the d20. A third failure that does not
 * revive it defeats it.
 */
internal fun Actor.deathSaving(state: DndState, dice: Dice, rulebook: Rulebook, advantage: Boolean = false): List<Occurrence<DndEvent>> {
    val bonus = itemBonus(Item.Bonus.To.SavingThrows, rulebook) - d20Penalty + state.auraBonus(this, rulebook)
    val made = rollD20Test(if (advantage) Edge.Advantage else Edge.None, bonus, RollBonus.Roll.SavingThrows, dice)
    val failures = when (val outcome = DeathSave.of(made.natural, made.total)) {
        DeathSave.Revived, DeathSave.Success -> 0
        is DeathSave.Failures -> outcome.count
    }
    val rolled = Occurrence.Own(DndEvent.DeathSaveRolled(id, made.natural, made.total, made.setAside))
    if (deathSaves.failures + failures < Actor.DeathSaves.MOST) return listOf(rolled)
    return listOf(rolled, Occurrence.Told(NarrativeEvent.ActorDefeated(id)))
}
