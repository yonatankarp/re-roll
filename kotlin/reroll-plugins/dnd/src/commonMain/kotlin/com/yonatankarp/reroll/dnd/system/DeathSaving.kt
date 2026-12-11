package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.dice.d20
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.health.DeathSave
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * This dying creature's Death Saving Throw: a d20, what the magic items it has at hand add to every save ([rulebook]),
 * 2 less for each level of Exhaustion, and what effects on it add to its saves, rolled after the d20. A third failure that does not
 * revive it defeats it.
 */
internal fun Actor.deathSaving(dice: Dice, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val natural = dice.d20(Edge.None, rerollOnes = false, thirdDie = false).natural
    val total = natural.value + itemBonus(Item.Bonus.To.SavingThrows, rulebook) - EXHAUSTION_PENALTY * exhaustion.levels + rolledBonus(RollBonus.Roll.SavingThrows, dice)
    val failures = when (val outcome = DeathSave.of(natural, total)) {
        DeathSave.Revived, DeathSave.Success -> 0
        is DeathSave.Failures -> outcome.count
    }
    val rolled = Occurrence.Own(DndEvent.DeathSaveRolled(id, natural, total))
    if (deathSaves.failures + failures < Actor.DeathSaves.MOST) return listOf(rolled)
    return listOf(rolled, Occurrence.Told(NarrativeEvent.ActorDefeated(id)))
}

private const val EXHAUSTION_PENALTY = 2
