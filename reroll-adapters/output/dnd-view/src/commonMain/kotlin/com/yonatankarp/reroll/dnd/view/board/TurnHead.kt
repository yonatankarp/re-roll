package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseForm
import com.yonatankarp.reroll.dnd.system.ChooseGuidedSkill
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.LuckOffer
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
 * action, Bonus Action and Reaction, each spent or not, and the feet it has left of the turn's whole movement, as
 * [Walking] reads them, none where the turn has no movement; none while it is asked anything else, such as a reaction.
 */
internal object TurnHead {
    fun of(resume: DndResume, state: DndState, walking: Walking): Combat.Turn? = when (resume) {
        is TurnOf -> of(resume.actor, state, walking)
        is MoveTo -> of(resume.actor, state, walking)
        is PickTargets -> of(resume.actor, state, walking)
        is AimArea -> of(resume.actor, state, walking)
        is InitiativeSwap, is CastOn, is MissedAttack, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill, is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer, is LuckOffer, is HitOffer,
        is ChooseCharacter, is GearChoice, is LevelChoice, is HitPointsChoice, is MakeHero, is ShopChoice, is ShortRestChoice,
        is PrepareChoice,
        -> null
    }

    private fun of(actor: ActorId, state: DndState, walking: Walking): Combat.Turn? = state.actors[actor]?.let { mover ->
        val budget = mover.budget
        val left = walking.left(state, mover)
        val whole = walking.whole(state, mover)
        Combat.Turn(
            listOf(
                Combat.Turn.Mark("Action", !budget.action),
                Combat.Turn.Mark("Bonus action", !budget.bonusAction),
                Combat.Turn.Mark("Reaction", !budget.reaction),
            ),
            movement = share(left, whole)?.let { Combat.Turn.Movement(it, "$left of $whole ft left") },
        )
    }
}
