package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A step of making or levelling up a character, drawn in place of its decision's options: the ways in before a hero is
 * chosen, the hero sheet as each of its parts, and a level's pick as its cards; none for any other decision.
 */
internal class Creations(rulebook: Rulebook, names: Names, words: ContentWords) {
    private val cards = PickCards(names, words)
    private val waysIn = WaysIn(rulebook, names)
    private val heroSheets = HeroSheets(rulebook, names, words)

    fun of(pending: Pending<DndFrame, DndResume>, state: DndState): Creation? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> when (val resume = pending.decision.resume) {
            is LevelChoice -> levelUp(resume)
            is ChooseCharacter -> waysIn.of(resume, state)
            is MakeHero -> heroSheets.of(resume, state)
            is GearChoice, is ShopChoice, is TurnOf, is MissedAttack, is InitiativeSwap, is CastOn, is ChooseCommand, is ChooseHindrance, is MoveTo, is PickTargets,
            is ShortRestChoice, is AimArea, is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer, is LuckOffer,
            -> null
        }
    }

    /** A level's pick: the level reached, and a card for each pick offered, in the order offered. */
    private fun levelUp(choice: LevelChoice): Creation = Creation(
        steps = emptyList(),
        heading = "Level ${choice.level.value}",
        intro = null,
        choices = choice.offered.map { (pick, option) -> cards.of(option.id, pick) },
        summary = emptyList(),
        doors = emptyList(),
        groups = emptyList(),
        steppers = null,
        hero = null,
        review = emptyList(),
        next = null,
    )
}
