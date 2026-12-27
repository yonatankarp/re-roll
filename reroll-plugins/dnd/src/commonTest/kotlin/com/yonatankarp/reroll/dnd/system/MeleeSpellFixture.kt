package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardFirstLevelKnowing
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.spellcasting.CHILL_TOUCH
import com.yonatankarp.reroll.dnd.spellcasting.SHOCKING_GRASP
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// A wizard who touches its foes: the wizard pregen at level 1 knowing Chill Touch and Shocking Grasp for its cantrips,
// in its gear (a dagger and a shortbow), with its 8 Hit Points.

/** The wizard pregen's first level with Chill Touch and Shocking Grasp for its cantrips. */
val A_TOUCHING_WIZARD_BUILD = buildOf(
    wizardScores, SAGE, wizardIncrease, listOf(wizardFirstLevelKnowing(cantrips = listOf(CHILL_TOUCH, SHOCKING_GRASP))),
).built()

/** The touching wizard as the player, having spent [spent]. */
fun aTouchingWizard(spent: Actor.Spent = Actor.Spent.Nothing): Actor =
    thePlayer(SRD_WIZARD).copy(build = A_TOUCHING_WIZARD_BUILD, spent = spent)

val CAST_CHILL_TOUCH = KnownAction.Id.Cast(CHILL_TOUCH.id)
val CAST_SHOCKING_GRASP = KnownAction.Id.Cast(SHOCKING_GRASP.id)

/** Chill Touch's hold on healing, cast by [caster], until the end of its next turn. */
fun chillTouchedBy(caster: ActorId) = ActiveEffect(
    ActiveEffect.Source.of(CAST_CHILL_TOUCH.key), caster, ActiveEffect.What.Changes(Modifier.NoHealing),
    ActiveEffect.Lasts.UntilCastersNextTurnEnds,
)

/** Shocking Grasp's bar on Opportunity Attacks, cast by [caster], until the start of [target]'s turn in [round]. */
fun shockedBy(caster: ActorId, target: ActorId, round: Int) = ActiveEffect(
    ActiveEffect.Source.of(CAST_SHOCKING_GRASP.key), caster, ActiveEffect.What.Changes(Modifier.NoOpportunityAttacks),
    ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(target, round),
)
