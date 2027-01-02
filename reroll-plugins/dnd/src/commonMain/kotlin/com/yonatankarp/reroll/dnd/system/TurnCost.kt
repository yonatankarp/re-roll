package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

/**
 * What a choice on its turn costs the creature taking it: nothing, a part of its turn, or some of its movement. It is
 * paid in one place, [paidAround], so no choice pays twice or not at all.
 */
internal sealed interface TurnCost {
    /** Nothing of the turn. */
    data object Free : TurnCost

    /** The [part] of its turn: its action, Bonus Action or Reaction. */
    data class Part(val part: Actor.Budget.Part) : TurnCost

    /** [feet] of its movement, spent on the square it stands on. */
    data class Movement(val feet: Int) : TurnCost

    /**
     * What [payer] did, [done], with this paid once around it: a part of its turn before what it did, movement after it,
     * on the square [payer] stands on in [state] (none without a square).
     */
    fun paidAround(
        payer: ActorId,
        state: DndState,
        done: SystemResult<DndEvent, DndFrame, DndResume>,
    ): SystemResult<DndEvent, DndFrame, DndResume> {
        val before = when (this) {
            is Part -> listOf(DndEvent.BudgetSpent(payer, part))
            Free, is Movement -> emptyList()
        }
        val after = when (this) {
            is Movement -> listOfNotNull(state.combat?.placement?.positions?.get(payer)?.let { DndEvent.Moved(payer, it, feet) })
            Free, is Part -> emptyList()
        }
        return SystemResult(
            events = before.map { Occurrence.Own(it) } + done.events + after.map { Occurrence.Own(it) },
            next = done.next,
        )
    }
}

/**
 * What [this] choice costs [taker] as it is taken. Moving costs nothing here: its walk spends the feet as it is made.
 * Running from the fight costs the runner nothing (the foes it leaves spend their Reactions on it). A spell or feature
 * whose creatures or area are chosen next costs nothing until they are, and is paid then ([castingCost],
 * [Feature.Activation.Cost.turnCost]), so going back from the choice spends nothing.
 */
internal fun TurnChoice.cost(taker: Actor, rulebook: Rulebook): TurnCost = when (this) {
    TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.PickUp, is TurnChoice.Flee -> TurnCost.Free
    is TurnChoice.StandUp -> TurnCost.Movement(feet)
    is TurnChoice.Door -> when (how) {
        TurnChoice.Door.How.Open, TurnChoice.Door.How.Close -> TurnCost.Free
        TurnChoice.Door.How.Force -> TurnCost.Part(Actor.Budget.Part.Action)
    }
    is TurnChoice.Dash -> TurnCost.Part(spending.part)
    is TurnChoice.Disengage -> TurnCost.Part(spending.part)
    is TurnChoice.Dodge -> TurnCost.Part(spending.part)
    is TurnChoice.Hide -> TurnCost.Part(spending.part)
    TurnChoice.Search, TurnChoice.Douse, is TurnChoice.Study, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree,
    is TurnChoice.Stabilise, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.Smash,
    -> TurnCost.Part(Actor.Budget.Part.Action)
    // A stat block's sure action or save printed with the Bonus Action takes it; every other action used takes the action.
    is TurnChoice.Use ->
        TurnCost.Part(if (taker.takesTheBonusAction(action, rulebook)) Actor.Budget.Part.BonusAction else Actor.Budget.Part.Action)
    // Nick makes the off-hand attack part of the Attack action; its once-a-turn use is the attack's own mark.
    is TurnChoice.OffHand -> if (nick) TurnCost.Free else TurnCost.Part(Actor.Budget.Part.BonusAction)
    is TurnChoice.Drink, is TurnChoice.Extend, is TurnChoice.MoveMark, is TurnChoice.LightUp -> TurnCost.Part(Actor.Budget.Part.BonusAction)
    is TurnChoice.UseFeature -> when (aim) {
        is TurnChoice.UseFeature.Aim.Choose -> TurnCost.Free
        TurnChoice.UseFeature.Aim.Itself, is TurnChoice.UseFeature.Aim.At -> taker.activationOf(this).second.cost.turnCost
    }
    is TurnChoice.Cast -> when (aim) {
        is TurnChoice.Cast.Aim.Choose, TurnChoice.Cast.Aim.Area -> TurnCost.Free
        is TurnChoice.Cast.Aim.At, TurnChoice.Cast.Aim.LowestHitPoints -> taker.castingCost(spell)
    }
    is TurnChoice.Read -> when (aim) {
        is TurnChoice.Cast.Aim.Choose, TurnChoice.Cast.Aim.Area -> TurnCost.Free
        is TurnChoice.Cast.Aim.At, TurnChoice.Cast.Aim.LowestHitPoints -> rulebook.readingCost(scroll)
    }
}

/** Whether [this] creature's stat block prints [action] with a Bonus Action. */
private fun Actor.takesTheBonusAction(action: KnownAction.Id, rulebook: Rulebook): Boolean =
    sureActionOf(action, rulebook)?.bonusAction == true || saveActionOf(action, rulebook)?.bonusAction == true

/** What [caster] pays of its turn to cast [spell]: the part its casting time spends. */
internal fun Actor.castingCost(spell: Spell.Id): TurnCost =
    TurnCost.Part(knownSpell(spell).castingTime.part)

/** What using a feature in a way that costs [this] pays of the turn. */
internal val Feature.Activation.Cost.turnCost: TurnCost
    get() = when (this) {
        Feature.Activation.Cost.Action -> TurnCost.Part(Actor.Budget.Part.Action)
        Feature.Activation.Cost.BonusAction -> TurnCost.Part(Actor.Budget.Part.BonusAction)
        Feature.Activation.Cost.Free -> TurnCost.Free
    }
