package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.health.DeathSave
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

// shortcut: proficiency in the saves of every ability, as Disciplined Survivor's, adds nothing here, weaker than its text
// read at its widest. Upgrade when the data tells a proficiency in Death Saving Throws apart.
/**
 * This dying creature's Death Saving Throw: a d20 (two, the higher kept and the lower set aside, with [advantage] or a
 * feature that gives it), which counts as a 20 from the face a feature of its turns into one ([countsAs]), what the magic items it has
 * at hand add to every save ([rulebook]), 2 less for each level of Exhaustion, the best aura of saves it stands in, in
 * [state] ([auraBonus]), and what effects on it add to its saves, rolled after the d20. A third failure that does not
 * revive it defeats it.
 */
internal fun Actor.deathSaving(state: DndState, dice: Dice, rulebook: Rulebook, advantage: Boolean = false): List<Occurrence<DndEvent>> {
    val bonus = itemBonus(Item.Bonus.To.SavingThrows, rulebook) - d20Penalty + state.auraBonus(this, rulebook)
    val advantaged = advantage || Passive.DeathSaveAdvantage in build?.passives.orEmpty()
    val made = rollD20Test(if (advantaged) Edge.Advantage else Edge.None, bonus, RollBonus.Roll.SavingThrows, dice)
    val counts = countsAs(made.natural)
    val total = made.total + counts.value - made.natural.value
    val failures = when (val outcome = DeathSave.of(counts, total)) {
        DeathSave.Revived, DeathSave.Success -> 0
        is DeathSave.Failures -> outcome.count
    }
    val rolled = Occurrence.Own(DndEvent.DeathSaveRolled(id, counts, total, made.setAside, made.natural.takeIf { it != counts }))
    if (deathSaves.failures + failures < Actor.DeathSaves.MOST) return listOf(rolled)
    return listOf(rolled, Occurrence.Told(NarrativeEvent.ActorDefeated(id)))
}

// What a Death Saving Throw's d20 showing [natural] counts as: a 20 from the lowest face a feature turns into one.
private fun Actor.countsAs(natural: D20Face): D20Face {
    val from = build?.passives.orEmpty().filterIsInstance<Passive.DeathSaveTwenty>().minOfOrNull { it.from } ?: return natural
    return if (natural >= from) D20Face.TWENTY else natural
}
