package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseGuidedSkill
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.run.turn.Pending

/**
 * What a decision of the rules asks, in words, where the rules ask it by a creature's id: a fight's turn ("Round 1:
 * Corin Vale's turn (8 HP).") or a dying creature's ("Corin Vale is dying."), and the effect a spell or a mark gives its
 * target ("Which effect on Goblin?"). The story's decisions and any other of the rules' ask in their own words, so none.
 */
internal class Prompts(private val names: Names) {
    fun of(pending: Pending<DndFrame, DndResume>, state: DndState): String? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> ofSystem(pending.decision.resume, state)
    }

    private fun ofSystem(resume: DndResume, state: DndState): String? {
        (resume as? TurnOf)?.let { return turn(it, state) }
        val target = (resume as? ChooseCommand)?.target ?: (resume as? ChooseCondition)?.target ?: (resume as? ChooseHindrance)?.target
            ?: (resume as? ChooseGuidedSkill)?.target
        return target?.let { "Which effect on ${names.of(it, state)}?" }
    }

    // A dying creature's turn offers its Death Saving Throw alone, as the rules ask it.
    private fun turn(turn: TurnOf, state: DndState): String? {
        val name = names.of(turn.actor, state)
        if (turn.choices == listOf(TurnChoice.DeathSave)) return "$name is dying."
        val round = state.combat?.round ?: return null
        val hp = state.actors[turn.actor]?.hp ?: return null
        return "Round $round: $name's turn ($hp HP)."
    }
}
