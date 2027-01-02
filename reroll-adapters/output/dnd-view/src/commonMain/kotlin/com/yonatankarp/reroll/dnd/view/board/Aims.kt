package com.yonatankarp.reroll.dnd.view.board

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
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * What a decision asked in a fight offers on the fighters' tokens: the options aimed at each, in the order offered, the
 * one asked holding those aimed at no one in particular; a square to walk or aim at is answered on the board, and
 * casting or turning back from picking targets in the picking bar, so neither is on a token. A turn's Study stays in
 * the list, so a foe out of reach says so rather than offering only Study. Also whom a turn could strike at, and the
 * option that ends it.
 */
internal object Aims {
    /** The options of [decision] aimed at each fighter, by its id. */
    fun of(decision: Decision<DndFrame, DndResume>): Map<ActorId, List<Option.Id>> {
        val asked = decision.actor
        val aimed = when (val resume = decision.resume) {
            is TurnOf -> resume.choices.filterNot { it is TurnChoice.Study }
                .mapNotNull { choice -> targetOf(choice, resume.actor)?.let { it to choice.option.id } }
            is MoveTo -> resume.offered.mapNotNull {
                when (it.what) {
                    is MoveTo.Step.Walking -> null
                    MoveTo.Step.Stay -> asked to it.option.id
                }
            }
            is PickTargets -> resume.offered.mapNotNull {
                when (val what = it.what) {
                    is PickTargets.Offered.Add -> what.candidate.id to it.option.id
                    is PickTargets.Offered.TakeBack -> what.candidate.id to it.option.id
                    PickTargets.Offered.Done, PickTargets.Offered.Back -> null
                }
            }
            is AimArea -> resume.offered.mapNotNull {
                when (it.what) {
                    is AimArea.Aimed.At -> null
                    AimArea.Aimed.Back -> asked to it.option.id
                }
            }
            is ChooseRetarget -> resume.offered.map { it.what to it.option.id }
            is InitiativeSwap, is CastOn, is MissedAttack, is ReactionOffer, is LuckOffer, is HitOffer, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill, is ChooseOrbType, is ChooseLeap,
            is ChooseCharacter, is GearChoice, is LevelChoice, is HitPointsChoice, is MakeHero, is ShopChoice, is ShortRestChoice,
            is PrepareChoice,
            -> decision.options.map { asked to it.id }
        }
        return aimed.groupBy({ it.first }, { it.second })
    }

    /**
     * Whom the turn [decision] asks could strike at or study, any of the creatures it names, or whom a lost attack it
     * asks about may go to; none for any other decision.
     */
    fun targets(decision: Decision<DndFrame, DndResume>): Set<ActorId> = when (val resume = decision.resume) {
        is TurnOf -> resume.choices.mapNotNull { targetOf(it, resume.actor) }.toSet()
        is ChooseRetarget -> resume.candidates.toSet()
        is MoveTo, is PickTargets, is AimArea, is InitiativeSwap, is CastOn, is MissedAttack, is ReactionOffer, is LuckOffer, is HitOffer, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill,
        is ChooseOrbType, is ChooseLeap, is ChooseCharacter, is GearChoice, is LevelChoice, is HitPointsChoice, is MakeHero, is ShopChoice,
        is ShortRestChoice, is PrepareChoice,
        -> emptySet()
    }

    /** The option that ends the turn [decision] asks, none for any other decision. */
    fun endTurn(decision: Decision<DndFrame, DndResume>): Option.Id? = when (val resume = decision.resume) {
        is TurnOf -> resume.choices.firstOrNull { it is TurnChoice.Pass }?.option?.id
        is MoveTo, is PickTargets, is AimArea, is InitiativeSwap, is CastOn, is MissedAttack, is ReactionOffer, is LuckOffer, is HitOffer, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill,
        is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ChooseCharacter, is GearChoice, is LevelChoice, is HitPointsChoice, is MakeHero, is ShopChoice,
        is ShortRestChoice, is PrepareChoice,
        -> null
    }

    /**
     * The fighter [choice], taken by [actor], is aimed at: the creature it names, or the one taking it when it names
     * none or many chosen later; none for walking, whose squares answer on the board, nor for an attack on an object,
     * which no creature answers (the option list offers it until the board shows objects, #356 S3e).
     */
    private fun targetOf(choice: TurnChoice, actor: ActorId): ActorId? = when (choice) {
        is TurnChoice.Move, is TurnChoice.Smash, is TurnChoice.Door -> null
        TurnChoice.Pass, TurnChoice.DeathSave, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.StandUp,
        is TurnChoice.Dash, is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, is TurnChoice.Flee, is TurnChoice.PickUp,
        -> actor
        is TurnChoice.Study -> choice.foe
        is TurnChoice.HelpAttack -> choice.foe
        is TurnChoice.HelpCheck -> choice.ally
        is TurnChoice.Shake -> choice.ally
        is TurnChoice.BreakFree -> choice.caster
        is TurnChoice.Stabilise -> choice.ally
        is TurnChoice.Grapple -> choice.foe
        is TurnChoice.Shove -> choice.foe
        is TurnChoice.Escape -> choice.grappler
        is TurnChoice.OffHand -> choice.target
        is TurnChoice.Drink -> choice.drinker
        is TurnChoice.Read -> choice.aim.target ?: actor
        is TurnChoice.Cast -> choice.aim.target ?: actor
        is TurnChoice.MoveMark -> choice.target
        is TurnChoice.Extend -> choice.user
        is TurnChoice.UseFeature -> when (val aim = choice.aim) {
            TurnChoice.UseFeature.Aim.Itself -> choice.user
            is TurnChoice.UseFeature.Aim.At -> aim.id
            is TurnChoice.UseFeature.Aim.Choose -> actor
        }
        is TurnChoice.Use -> choice.target
    }
}

/** The creature a spell is all aimed at, none where it is aimed at several or an area. */
private val TurnChoice.Cast.Aim.target: ActorId?
    get() = when (this) {
        is TurnChoice.Cast.Aim.At -> target
        is TurnChoice.Cast.Aim.Choose, TurnChoice.Cast.Aim.LowestHitPoints, TurnChoice.Cast.Aim.Area -> null
    }
