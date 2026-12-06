package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.health.DeathSave
import com.yonatankarp.reroll.dnd.state.Actor.DeathSaves.Companion.MOST
import com.yonatankarp.reroll.kernel.system.ActorId
import com.yonatankarp.reroll.kernel.system.SystemState

/** What the D&D rules keep about a run: its actors, each under its own id. */
class DndState(actors: List<Actor>) : SystemState {
    val actors: Map<ActorId, Actor> = actors.associateBy { it.id }

    init {
        require(this.actors.size == actors.size) { "Two actors share an id" }
    }

    /** The state after [event]. Every event is about an actor in the state: the rules made it for one. */
    fun apply(event: DndEvent): DndState {
        val actor = checkNotNull(actors[event.actor]) { "Unknown actor ${event.actor.value}" }
        val changed = when (event) {
            is DndEvent.Damaged -> actor.damaged(event)
            is DndEvent.Healed -> actor.healed(event.amount)
            is DndEvent.TempHpGained -> actor.copy(tempHp = maxOf(actor.tempHp, event.amount))
            is DndEvent.DeathSaveRolled -> actor.deathSaveRolled(DeathSave.of(event.counts, event.total))
            is DndEvent.Stabilized -> actor.copy(deathSaves = Actor.DeathSaves.Stable)
            is DndEvent.EffectAdded -> actor.copy(effects = actor.effects + event.effect)
            is DndEvent.EffectEnded -> actor.copy(
                effects = actor.effects.filterNot {
                    it.source == event.source && (event.caster == null || it.caster == event.caster)
                },
            )
            is DndEvent.ConditionRemoved ->
                actor.copy(effects = actor.effects.filterNot { it.what == ActiveEffect.What.Has(event.condition) })
            is DndEvent.ExhaustionChanged -> actor.copy(exhaustion = actor.exhaustion + event.levels)
            is DndEvent.ExhaustedToDeath ->
                actor.copy(hp = 0, tempHp = 0, deathSaves = Actor.DeathSaves(0, MOST))
        }
        return DndState(actors.values.map { if (it.id == actor.id) changed else it })
    }

    override fun equals(other: Any?): Boolean = other is DndState && other.actors == actors

    override fun hashCode(): Int = actors.hashCode()

    override fun toString(): String = "DndState(${actors.values})"
}

// Temporary Hit Points take the damage first. Damage that reaches a dying party member fails a Death Saving Throw,
// two on a critical hit, and one that was Stable starts its count again from nothing.
private fun Actor.damaged(event: DndEvent.Damaged): Actor {
    val absorbed = minOf(tempHp, event.amount)
    val remaining = event.amount - absorbed
    val wasDown = hp == 0
    val hitWhileDown = if (wasDown && remaining > 0 && side == Actor.Side.Party) (if (event.critical) 2 else 1) else 0
    val counted = if (hitWhileDown > 0 && isStable) Actor.DeathSaves.None else deathSaves
    return copy(
        tempHp = tempHp - absorbed,
        hp = maxOf(0, hp - remaining),
        deathSaves = if (event.massive) counted.copy(failures = MOST) else counted.plus(0, hitWhileDown),
    )
}

// Any healing clears the Death Saving Throws, even none at 0 Hit Points.
private fun Actor.healed(amount: Int): Actor {
    check(amount <= Int.MAX_VALUE - hp) { "Hit Points can't go past ${Int.MAX_VALUE}" }
    return copy(hp = hp + amount, deathSaves = Actor.DeathSaves.None)
}

private fun Actor.deathSaveRolled(outcome: DeathSave): Actor = when (outcome) {
    DeathSave.Revived -> copy(hp = 1, deathSaves = Actor.DeathSaves.None)
    DeathSave.Success -> copy(deathSaves = deathSaves.plus(1, 0))
    is DeathSave.Failures -> copy(deathSaves = deathSaves.plus(0, outcome.count))
}
