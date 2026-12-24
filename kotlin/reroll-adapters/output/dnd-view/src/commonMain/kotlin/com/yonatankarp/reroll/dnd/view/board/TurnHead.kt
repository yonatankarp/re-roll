package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * What is left of a turn while its creature is asked what to do with it, walks or picks targets or aims an area: its
 * action, Bonus Action and Reaction, each spent or not; none while it is asked anything else, such as a reaction.
 */
internal object TurnHead {
    // shortcut: no movement left, as the turn's whole speed with its dashes is the rules' own; read it once the rules
    // show it (#284 R1).
    fun of(resume: DndResume, state: DndState): Combat.Turn? = when (resume) {
        is TurnOf -> of(resume.actor, state)
        is MoveTo -> of(resume.actor, state)
        is PickTargets -> of(resume.actor, state)
        is AimArea -> of(resume.actor, state)
        is InitiativeSwap, is MissedAttack, is ChooseCommand, is ChooseHindrance, is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer,
        is ChooseCharacter, is GearChoice, is LevelChoice, is MakeHero, is ShopChoice, is ShortRestChoice,
        is PrepareChoice,
        -> null
    }

    private fun of(actor: ActorId, state: DndState): Combat.Turn? = state.actors[actor]?.budget?.let { budget ->
        Combat.Turn(
            listOf(
                Combat.Turn.Mark("Action", !budget.action),
                Combat.Turn.Mark("Bonus action", !budget.bonusAction),
                Combat.Turn.Mark("Reaction", !budget.reaction),
            ),
            movement = null,
        )
    }
}
