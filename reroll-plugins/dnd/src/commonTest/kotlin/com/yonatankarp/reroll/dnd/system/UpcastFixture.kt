package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.wizardFirstLevelKnowing
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Casters with a slot above a spell's own level: the wizard or cleric pregen knowing one levelled spell alone, with
// nothing answered past level 1; goblin warriors on 5,1 and 9,1 and one of 4 Hit Points on 7,1.

/** The wizard pregen as the player at [level] and [hp], knowing [spell] as its only levelled spell and nothing past level 1. */
fun aWizardOnlyKnowing(spell: Spell, level: Int, hp: Int): Actor = thePlayer(SRD_WIZARD).copy(
    build = buildOf(wizardScores, SAGE, wizardIncrease, listOf(wizardFirstLevelKnowing(listOf(spell))) + List(level - 1) { level(WIZARD) }).built(),
    hp = hp,
)

/** The cleric pregen as the player at [level] and [hp], knowing [spell] as its only levelled spell. */
fun aClericOnlyKnowing(spell: Spell, level: Int, hp: Int): Actor = thePlayer(SRD_CLERIC).copy(
    build = clericPregen(level, levelled = listOf(spell)).built(),
    spent = withChannelDivinitySpent(level, Actor.Spent.Nothing),
    hp = hp,
)

/** [caster] on 5,5 among goblins on 5,1 and 9,1 and a bloodied one of 4 Hit Points on 7,1. */
fun threeGoblinsBefore(caster: Actor): DndState =
    anArena(caster to Square(5, 5), aGoblin() to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1), aGoblin(GOBLIN_3, hp = 4) to Square(7, 1))

/** [creature]'s Wisdom save against DC 13, rolled [natural], a goblin warrior's total one less. */
fun savingWisdom(creature: ActorId, natural: Int): Occurrence<DndEvent> = Occurrence.Own(aSave(creature, Ability.Wisdom, 13, natural, natural - 1))

/** The saves [frame] makes on dice showing [faces], in the order they are rolled. */
fun DndState.savesOf(frame: DndFrame, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(frame, *faces).events.filter { it is Occurrence.Own && (it.event as? DndEvent.RollReported)?.against is DndEvent.RollReported.Against.Save }
