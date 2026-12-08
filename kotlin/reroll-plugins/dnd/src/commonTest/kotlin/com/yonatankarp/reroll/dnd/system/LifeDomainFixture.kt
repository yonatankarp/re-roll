package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.feature.PRESERVE_LIFE
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence

// The Life Domain's Preserve Life, Aid and Lesser Restoration on a level 3 Life cleric's turn, and the clerics and
// choices the tests of them share.

/** The option to use Preserve Life, choosing whom it heals. */
val PRESERVE_LIFE_OPTION = Option(Option.Id("feature:srd52:feature/preserve-life:0|pick"), "Preserve Life: choose up to 20 targets")

/** [user]'s choice of Preserve Life, as taken. */
fun usingPreserveLife(user: ActorId = ActorId.PLAYER) = DndFrame.TakeAction(
    user,
    TurnChoice.UseFeature(user, PRESERVE_LIFE.id, 0, "Preserve Life", TurnChoice.UseFeature.Aim.Choose(20)),
)

/** The player using Preserve Life on those it [picked]. */
fun preservingLifeOf(picked: List<ActorId>) = DndFrame.UseFeatureOn(ActorId.PLAYER, PRESERVE_LIFE.id, 0, picked)

/** The player choosing whom Preserve Life heals, having [picked] those so far. */
fun choosingWhomToPreserve(picked: List<ActorId> = emptyList()) =
    DndFrame.ChooseFeatureTargets(ActorId.PLAYER, PRESERVE_LIFE.id, 0, picked)

/** The level 3 Life cleric as the player, at its full 24 Hit Points or [hp], having spent [spent], with [budget] left and [effects] on it. */
fun theLifeCleric(
    hp: Int? = null,
    spent: Actor.Spent = Actor.Spent.Nothing,
    budget: Actor.Budget = Actor.Budget.Whole,
    effects: List<ActiveEffect> = emptyList(),
): Actor = theClericAt(3, LIFE_DOMAIN, hp = hp, spent = spent, budget = budget, effects = effects)

/** A cleric companion [id] of [level], a Life cleric from level 3, at its full Hit Points or [hp], having spent [spent]. */
fun aClericCompanion(id: ActorId = ALLY, level: Int = 3, hp: Int? = null, spent: Actor.Spent = Actor.Spent.Nothing): Actor {
    val build = clericPregen(level, domain = LIFE_DOMAIN.takeIf { level >= 3 }).built()
    return aCompanion(id, pregen = SRD_CLERIC, build = build, hp = hp ?: build.maxHp, spent = spent)
}

/** Paying for Preserve Life: the action, then a use of Channel Divinity. */
val PRESERVE_LIFE_PAID: List<Occurrence<DndEvent>> = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)),
    Occurrence.Own(DndEvent.ResourceSpent(ActorId.PLAYER, CHANNEL_DIVINITY_POOL, 1)),
)

/** What follows the player acting: whether the fight is over, then the rest of its turn. */
val DONE_ACTING: List<Next<DndFrame, DndResume>> =
    listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(ActorId.PLAYER)))

/** [target] regaining [amount] Hit Points. */
fun regained(target: ActorId, amount: Int): Occurrence<DndEvent> = Occurrence.Own(DndEvent.Healed(target, amount))

/** The player's hiding given away. */
val HIDING_GIVEN_AWAY: Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.EffectEnded(ActorId.PLAYER, ActiveEffect.Source.of("tactic:hide"), null))
