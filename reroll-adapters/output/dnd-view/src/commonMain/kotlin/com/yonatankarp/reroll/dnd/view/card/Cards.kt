package com.yonatankarp.reroll.dnd.view.card

import com.yonatankarp.reroll.application.port.input.shown.Card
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
import com.yonatankarp.reroll.dnd.system.DndFrame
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
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.coins
import com.yonatankarp.reroll.run.turn.Pending

/**
 * The moment treasure is found, shown as a card above the choice of what to put on: the coins and each item found, in
 * the order found, and the purse they went into; no card for any other decision.
 */
internal class Cards(private val names: Names) {
    fun of(pending: Pending<DndFrame, DndResume>, state: DndState): Card? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> when (val resume = pending.decision.resume) {
            is GearChoice -> when (val step = resume.step) {
                is DndFrame.GearStep -> found(step, state)
                is DndFrame.GearAtRest -> null
            }
            is ChooseCharacter, is LevelChoice, is HitPointsChoice, is MakeHero, is ShopChoice, is TurnOf, is MissedAttack,
            is InitiativeSwap, is CastOn, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill, is MoveTo, is PickTargets, is ShortRestChoice, is AimArea,
            is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer, is LuckOffer, is HitOffer, is PrepareChoice,
            -> null
        }
    }

    private fun found(step: DndFrame.GearStep, state: DndState): Card {
        val lines = listOfNotNull(step.gold.takeIf { it > Coins.None }?.let(::coins)) + step.items.map(names::nameOf)
        return Card("Found", Card.Icon.Coin, lines, "Purse: ${coins(state.gold)}")
    }
}
