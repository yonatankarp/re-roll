package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Studying a foe in a fight, to learn what it is.

/**
 * The foes [this] creature can study, each with the skill its stat block's creature type calls for: each still standing
 * that its side knows of, in the fight's order.
 */
internal fun Actor.studying(state: DndState, rulebook: Rulebook): List<TurnChoice> {
    val combat = state.combat ?: return emptyList()
    val known = state.knownBy(side, rulebook)
    return combat.order.map(state.actors::getValue).filter { it.side != side && !it.isDown && known(it) }
        .map { TurnChoice.Study(it.id, it.statBlock(rulebook).creatureType.studiedWith) }
}

/**
 * [studier] studies [foe] with its action: a check with [skill] against DC 15. What it learns changes nothing the rules
 * read, so only the roll is reported.
 */
internal fun DndState.studied(
    studier: ActorId,
    foe: ActorId,
    skill: Skill,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val made = DndEvent.RollReported.Against.Check.Made.ToStudy(skill, foe)
    val rolled = checkedInAFight(actors.getValue(studier), DndCheck.OfSkill(skill, STUDY_DC), rulebook, dice, made)
    return listOf(Occurrence.Own(DndEvent.BudgetSpent(studier, Actor.Budget.Part.Action))) + rolled.events
}

private val STUDY_DC = Dc.of(15)
