package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// What a creature does with the choice it took on its turn, and what follows it doing so.

/**
 * What [frame]'s creature does with the choice it took, paid for apart ([TurnCost.paidAround]): its events and what
 * follows.
 */
internal fun taken(frame: DndFrame.TakeAction, state: DndState, rulebook: Rulebook, dice: Dice): Stepped = when (frame.choice) {
    TurnChoice.Pass -> SystemResult(next = listOf(Next.Run(DndFrame.EndTurn)))
    TurnChoice.DeathSave -> SystemResult(
        events = state.actors.getValue(frame.actor).let {
            it.luckSpent(frame.luck, Passive.Lucky.Test.Save, rulebook) +
                it.deathSaving(state, dice, rulebook, advantage = it.spendsLuck(frame.luck, Passive.Lucky.Test.Save, rulebook))
        },
        next = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.EndTurn)),
    )
    is TurnChoice.Move -> SystemResult(next = listOf(Next.Ask(whereTo(state, frame.actor, rulebook))))
    is TurnChoice.StandUp -> SystemResult(events = standUp(frame.actor))
    is TurnChoice.Dash -> SystemResult(events = took(frame.actor, Tactic.Dash, frame.choice.spending))
    is TurnChoice.Disengage -> SystemResult(events = took(frame.actor, Tactic.Disengage, frame.choice.spending))
    is TurnChoice.Dodge -> {
        val dodged = took(frame.actor, Tactic.Dodge, frame.choice.spending)
        // Dodging with the action is done with it, as an attack is; with the Bonus Action the turn goes on.
        when (frame.choice.spending) {
            TurnChoice.Spending.Action -> SystemResult(events = dodged, next = doneActing(frame.actor))
            TurnChoice.Spending.BonusAction -> SystemResult(events = dodged)
        }
    }
    is TurnChoice.Hide -> SystemResult(
        events = state.hidden(state.actors.getValue(frame.actor), rulebook, dice),
        next = doneActing(frame.actor),
    )
    TurnChoice.Search ->
        SystemResult(events = state.searched(frame.actor, rulebook, dice), next = doneActing(frame.actor))
    is TurnChoice.LightUp ->
        SystemResult(events = lightingUp(state.actors.getValue(frame.actor), frame.choice.item, frame.choice.glow, rulebook))
    TurnChoice.Douse -> SystemResult(events = state.dousing(state.actors.getValue(frame.actor), rulebook), next = doneActing(frame.actor))
    is TurnChoice.Study -> SystemResult(
        events = state.studied(frame.actor, frame.choice.foe, frame.choice.skill, rulebook, dice),
        next = doneActing(frame.actor),
    )
    is TurnChoice.HelpAttack -> SystemResult(
        events = listOf(helped(frame.actor, frame.choice.foe, Modifier.OpenToTheNextAttack)),
        next = doneActing(frame.actor),
    )
    is TurnChoice.HelpCheck -> SystemResult(
        events = listOf(helped(frame.actor, frame.choice.ally, Modifier.AdvantageOnChecks)),
        next = doneActing(frame.actor),
    )
    is TurnChoice.Shake -> SystemResult(
        events = state.actors.getValue(frame.choice.ally).shakenAwake(),
        next = doneActing(frame.actor),
    )
    is TurnChoice.BreakFree -> SystemResult(
        events = state.actors.getValue(frame.actor).luckSpent(frame.luck, Passive.Lucky.Test.Check, rulebook) +
            state.brokeFree(
                frame.actor, frame.choice, rulebook, dice,
                lucky = state.actors.getValue(frame.actor).spendsLuck(frame.luck, Passive.Lucky.Test.Check, rulebook),
            ),
        next = doneActing(frame.actor),
    )
    is TurnChoice.Stabilise -> SystemResult(
        events = state.stabilised(state.actors.getValue(frame.actor), frame.choice.ally, rulebook, dice),
        next = doneActing(frame.actor),
    )
    is TurnChoice.Grapple -> SystemResult(
        events = state.grappled(frame.actor, frame.choice.foe, frame.choice.dc, rulebook, dice),
        next = doneActing(frame.actor),
    )
    is TurnChoice.Shove -> SystemResult(
        events = state.shoved(
            frame.actor, frame.choice.foe, frame.choice.how, frame.choice.dc, rulebook, dice,
        ),
        next = doneActing(frame.actor),
    )
    is TurnChoice.Escape -> SystemResult(
        events = state.actors.getValue(frame.actor).luckSpent(frame.luck, Passive.Lucky.Test.Check, rulebook) +
            state.escaped(
                frame.actor, frame.choice.grappler, frame.choice.source, rulebook, dice,
                lucky = state.actors.getValue(frame.actor).spendsLuck(frame.luck, Passive.Lucky.Test.Check, rulebook),
            ),
        next = doneActing(frame.actor),
    )
    is TurnChoice.OffHand -> {
        state.actors.getValue(frame.actor).offHand(frame.choice).thenDoneActing(frame.actor)
    }
    is TurnChoice.PickUp ->
        SystemResult(events = listOf(Occurrence.Own(DndEvent.ItemPickedUp(frame.actor, frame.choice.place))))
    is TurnChoice.Flee -> {
        val attacks = state.provokedByFleeing(state.actors.getValue(frame.actor), rulebook)
        SystemResult(
            next = attacks.map { Next.Run(state.rollOf(it, frame.actor)) } +
                Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.Escape(frame.actor)),
        )
    }
    is TurnChoice.Drink -> SystemResult(
        events = drunkInFight(frame.choice, state, rulebook, dice),
        next = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(frame.actor))),
    )
    is TurnChoice.Extend ->
        SystemResult(events = extended(frame.choice), next = doneActing(frame.actor))
    is TurnChoice.MoveMark -> state.markMoved(state.actors.getValue(frame.actor), frame.choice, rulebook).thenDoneActing(frame.actor)
    is TurnChoice.UseFeature -> when (frame.choice.aim) {
        is TurnChoice.UseFeature.Aim.Choose -> SystemResult(
            next = listOf(Next.Run(DndFrame.ChooseFeatureTargets(frame.actor, frame.choice.feature, frame.choice.activation, emptyList()))),
        )
        TurnChoice.UseFeature.Aim.Itself, is TurnChoice.UseFeature.Aim.At ->
            featureUsed(frame.choice, state, rulebook, dice).thenDoneActing(frame.actor)
    }
    is TurnChoice.Cast -> {
        val choice = frame.choice
        when (val aim = choice.aim) {
            is TurnChoice.Cast.Aim.Choose ->
                SystemResult(next = listOf(Next.Run(DndFrame.ChooseTargets(frame.actor, choice.spell, choice.slot, emptyList()))))
            is TurnChoice.Cast.Aim.At ->
                state.cast(frame.actor, choice.spell, choice.slot, rulebook, dice, choice.free) { List(it) { DndFrame.Dart.Aimed.At(aim.target) } }
                    .thenDoneActing(frame.actor)
            TurnChoice.Cast.Aim.LowestHitPoints -> {
                val spread = state.picksOf(state.actors.getValue(frame.actor), choice.spell, choice.slot, rulebook)
                state.cast(frame.actor, choice.spell, choice.slot, rulebook, dice) { spread.map(DndFrame.Dart.Aimed::At) }
                    .thenDoneActing(frame.actor)
            }
            TurnChoice.Cast.Aim.Area ->
                SystemResult(next = listOf(Next.Run(DndFrame.AimingArea(frame.actor, choice.spell, choice.slot))))
        }
    }
    is TurnChoice.Read -> {
        val read = frame.choice
        when (val aim = read.aim) {
            is TurnChoice.Cast.Aim.Choose -> SystemResult(next = listOf(Next.Run(DndFrame.ChooseReadTargets(frame.actor, read.scroll, emptyList()))))
            is TurnChoice.Cast.Aim.At ->
                state.read(frame.actor, read.scroll, rulebook, dice) { List(it) { DndFrame.Dart.Aimed.At(aim.target) } }.thenDoneActing(frame.actor)
            TurnChoice.Cast.Aim.LowestHitPoints -> {
                val spread = state.scrollPicksOf(state.actors.getValue(frame.actor), read.scroll, rulebook)
                state.read(frame.actor, read.scroll, rulebook, dice) { spread.map(DndFrame.Dart.Aimed::At) }.thenDoneActing(frame.actor)
            }
            TurnChoice.Cast.Aim.Area -> error("A scroll's darts are aimed at creatures, not an area")
        }
    }
    is TurnChoice.Door -> when (frame.choice.how) {
        TurnChoice.Door.How.Open, TurnChoice.Door.How.Close ->
            SystemResult(events = state.doorUsed(frame.actor, frame.choice, rulebook, dice))
        TurnChoice.Door.How.Force ->
            SystemResult(events = state.doorUsed(frame.actor, frame.choice, rulebook, dice), next = doneActing(frame.actor))
    }
    is TurnChoice.Smash -> {
        // Everyone a burst hurts keeps Concentration through it once it has gone off.
        val smashed = state.smashed(frame.actor, frame.choice, rulebook, dice)
        SystemResult(events = smashed, next = state.concentrationSaves(smashed) + doneActing(frame.actor))
    }
    is TurnChoice.Use -> state.forcedSave(frame.actor, frame.choice, rulebook, dice, frame.luck) ?: state.sureActed(frame.actor, frame.choice, rulebook, dice) ?: run {
        val (action, target) = frame.choice.action to frame.choice.target
        val attacker = state.actors.getValue(frame.actor)
        val attacks = attacker.routineOf(action, rulebook, attacker.slotFor(action, frame.choice.slot)).size
        state.attacked(frame.actor, action, frame.choice.slot, List(attacks) { target }, rulebook)
    }
}

/**
 * [actor]'s attacks with [action] as one choice makes them ([routineOf]), with the [chosen] slot or else the lowest that
 * will do, each at its own one of [targets], in order: the slot and a use of limited use spent first, then each attack
 * roll. The player casting a spell attack whose caster picks its damage type is asked
 * the type first ([ChooseOrbType]); anyone else's deals the type its target takes the most from.
 */
internal fun DndState.attacked(actor: ActorId, action: KnownAction.Id, chosen: Spell.Level?, targets: List<ActorId>, rulebook: Rulebook): Stepped {
    val attacker = actors.getValue(actor)
    val slot = attacker.slotFor(action, chosen)
    val routine = attacker.routineOf(action, rulebook, slot)
    check(routine.size == targets.size) { "${actor.value}'s ${action.key} makes ${routine.size} attacks, not ${targets.size}" }
    val paid = (slot?.let { attacker.slotSpent(it, this) }.orEmpty() + attacker.useSpentOn(action, rulebook))
        .map { Occurrence.Own(it) }
    val types = attacker.spellAttackOf(action)?.types.orEmpty()
    // shortcut: only a spell of one attack asks its type (no spell of several typed beams is written); ask once per cast when one is.
    val rolls: List<Next<DndFrame, DndResume>> = if (actor == ActorId.PLAYER && types.size > 1 && routine.size == 1) {
        val choice = ChooseOrbType(actor, routine.single(), targets.single(), slot, types)
        listOf(Next.Ask(Decision("dnd5.5e:orbType:${actor.value}", actor, "Which type of orb?", choice.options, choice)))
    } else {
        routine.zip(targets) { step, target -> Next.Run(DndFrame.AttackRoll(actor, step, target, slot = slot)) }
    }
    return SystemResult(events = paid, next = rolls + doneActing(actor))
}

/** What [this] did, then what follows [actor] doing what it chose with its action ([doneActing]). */
internal fun Stepped.thenDoneActing(actor: ActorId): Stepped = SystemResult(events = events, next = next + doneActing(actor))

/** What follows [actor] doing what it chose with its action: whether the fight is over, then what is left to do. */
internal fun doneActing(actor: ActorId) =
    listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(actor)))
