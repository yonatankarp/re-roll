package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

/** A minute of fighting with no one hurt, after which a fight ends as a stand-off. */
internal const val STAND_OFF_ROUNDS = 10

/**
 * Whether the fight in [state] is over, and how, once those kept until some creature is Bloodied have come in when it
 * is ([arrivingOnceBloodied]), the fight looked at again after. The player's character dead, or the whole party down with a foe
 * standing or still to arrive, defeats the party; the adventure may carry on from the second as a lost fight if the player is alive. A
 * party with no foe standing but those giving up ([givingUp]) and none still to arrive, or that has felled as many of a line as its encounter
 * says win the fight ([wonEarly]), wins, each foe giving up leaving first, and finds the loot, then chooses what of it
 * to put on.
 */
internal fun fightOver(state: DndState, rulebook: Rulebook): SystemResult<DndEvent, DndFrame, DndResume> {
    val combat = state.combat ?: return SystemResult()
    val arrived = state.arrivingOnceBloodied(rulebook)
    if (arrived.isNotEmpty()) return SystemResult(arrived.map { Occurrence.Own(it) }, next = listOf(Next.Run(DndFrame.CheckCombatEnd)))
    val fighters = combat.order.map { state.actors.getValue(it) }
    val enemyUp = fighters.filter { it.side == Actor.Side.Enemy && !it.isDown }
    val partyStanding = fighters.any { it.side == Actor.Side.Party && !it.isDown }
    val playerDead = state.actors.getValue(ActorId.PLAYER).isDead
    val toArrive = combat.plan.roundArrivals
    if (playerDead || (!partyStanding && (enemyUp.isNotEmpty() || toArrive))) {
        if (!playerDead && combat.options.defeatContinues) return SystemResult(state.ended(rulebook, Encounter.Outcome.Defeat))
        return SystemResult(listOf(Occurrence.Told(NarrativeEvent.PartyDefeated)))
    }
    val givingUp = enemyUp.mapNotNull { foe -> state.givingUp(foe, rulebook)?.let { foe to it } }
    if ((givingUp.size < enemyUp.size || toArrive) && !state.wonEarly(combat)) return SystemResult()
    // Each foe that gave up leaves as the fight is won, without the Opportunity Attacks of a fight still going on.
    var after = state
    val left = givingUp.flatMap { (foe, way) -> after.leaving(foe, way).also { after = after.afterOwn(it) } }
    val loot = combat.loot ?: return SystemResult(left + after.ended(rulebook, Encounter.Outcome.Victory))
    // Won without the player's character, by the companions while it was apart or by those apart while it was not, the
    // loot lies where they won it until no living member is left apart; who was there is read from the fight's order, as
    // a companion dying at its end leaves none away.
    val away = ActorId.PLAYER !in combat.order
    val found = DndEvent.TreasureFound(ActorId.PLAYER, loot.gold, loot.items, loot.items.filter(rulebook::isGear), held = away)
    if (away) return SystemResult(left + after.ended(rulebook, Encounter.Outcome.Victory) + Occurrence.Own(found))
    return SystemResult(
        events = left + after.ended(rulebook, Encounter.Outcome.Victory) + Occurrence.Own(found),
        next = listOf(Next.Run(DndFrame.GearStep(0, loot.gold, loot.items))),
    )
}

/**
 * The encounter [id] lost with no one to fight it, before any creature joins it or rolls: a defeat the story carries on
 * from where its [options] say it does, and otherwise the party's, as the player's character is not there to win it.
 */
internal fun lostUnfought(id: Encounter.Id, options: Encounter.Options): List<Occurrence<DndEvent>> =
    listOf(Occurrence.Told(NarrativeEvent.EncounterStarted(id))) +
        Occurrence.Told(if (options.defeatContinues) NarrativeEvent.EncounterEnded(id, Encounter.Outcome.Defeat) else NarrativeEvent.PartyDefeated)

/**
 * Whether some line of the fight's encounter has had as many of its creatures fall as win the fight: each down, or
 * gone from the fight by fleeing or surrendering; one still to arrive has not fallen.
 */
private fun DndState.wonEarly(combat: Combat): Boolean {
    val arriving = combat.plan.arrivals.map { it.actor }.toSet()
    return combat.plan.endings.any { ending ->
        ending.actors.count { actor -> actor !in arriving && actors[actor]?.isDown != false } >= ending.falls
    }
}

/**
 * The fight in [state] ending as a stand-off once the turn has passed into a tenth calm round: the party withdraws where
 * the story lets it and the stand-off is not counted a win, and otherwise the fight is won, without the loot.
 */
internal fun standOff(state: DndState, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val options = checkNotNull(state.combat) { "A stand-off outside a fight" }.options
    val withdraws = options.canFlee && !options.standOffWins
    return state.ended(rulebook, if (withdraws) Encounter.Outcome.Flee else Encounter.Outcome.Victory)
}

/**
 * Whether some monster is still to arrive in a round, as it begins or at an Initiative count: one kept until a creature is Bloodied may never come, as that
 * creature may leave the fight or fall unbloodied, so it holds no fight open.
 */
internal val FightPlan.roundArrivals: Boolean get() = arrivals.any { it.arrives is Arrives.Round || it.arrives is Arrives.Count }

/** The fight in [state] ending as the party runs from it. */
internal fun fled(state: DndState, rulebook: Rulebook): List<Occurrence<DndEvent>> = state.ended(rulebook, Encounter.Outcome.Flee)

// The fight ends, each who stays with more Hit Points than its maximum once what raised it is gone falls to it, and each
// who suffocated breathes again. Run from, its encounter's monsters stay as the party left them, breathing again too.
private fun DndState.ended(rulebook: Rulebook, outcome: Encounter.Outcome): List<Occurrence<DndEvent>> {
    val combat = checkNotNull(combat) { "A fight's end outside a fight" }
    val lowered = apply(DndEvent.CombatEnded).actors.values.mapNotNull { actor ->
        actor.maxHp(rulebook).takeIf { actor.hp > it }?.let { Occurrence.Own(DndEvent.HitPointsLowered(actor.id, it)) }
    }
    val retreated = when (outcome) {
        Encounter.Outcome.Flee -> listOf(Occurrence.Own(DndEvent.Retreated(combat.encounter, retreat(combat, rulebook))))
        Encounter.Outcome.Victory, Encounter.Outcome.Defeat -> emptyList()
    }
    return listOf(
        Occurrence.Told(NarrativeEvent.EncounterEnded(combat.encounter, outcome)),
        Occurrence.Own(DndEvent.CombatEnded),
    ) + retreated + lowered + breathingAgain().map { Occurrence.Own(it) }
}

/**
 * The monsters the party leaves behind as it runs from [combat]: each still alive as it is, with only the effects on it
 * that outlast the fight, its Hit Points kept to the maximum it has without the rest, the Temporary Hit Points a form
 * that ends with the fight makes vanish gone, and the Exhaustion it suffocated
 * taken off, as it breathes again, and each still to arrive: as
 * the party left it when it last ran from the fight, if it had arrived then, or fresh.
 */
private fun DndState.retreat(combat: Combat, rulebook: Rulebook): Retreat {
    val before = retreats[combat.encounter]?.standing.orEmpty()
    val (leftAsBefore, fresh) = combat.plan.arrivals.map { it.actor }.partition { it in before }
    return Retreat(
        standing = actors.values.filter { it.side == Actor.Side.Enemy && !it.isDead }.associate { foe ->
            val lasting = foe.effects.filter { outlasts(it, foe) }
            val hp = minOf(foe.hp, foe.copy(effects = lasting).maxHp(rulebook))
            // A form ends with its fight, and the Temporary Hit Points it makes vanish go with it.
            val vanish = foe.effects.any { it !in lasting && (it.modifier as? Modifier.Form)?.tempHpVanish == true }
            foe.id to Retreat.Foe(hp, if (vanish) 0 else foe.tempHp, foe.spent, lasting, foe.exhaustion + -foe.suffocatedLevels)
        } + leftAsBefore.associateWith { before.getValue(it) },
        toArrive = fresh.toSet(),
    )
}
