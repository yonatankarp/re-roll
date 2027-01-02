package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

// Hits dealt in fights set up by hand: the hit frame run on its own, on dice showing the faces a test lists.

/** What a hit came to, as a test compares it: what happened, and the faces of the dice it took. */
data class Dealt(val events: List<Occurrence<DndEvent>>, val rolls: List<Int>)

/** [attacker]'s hit with [action] on [target] in [state], [critical] and rolled with [edge], on dice showing [faces]. */
fun dealtIn(
    state: DndState,
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    vararg faces: Int,
    critical: Boolean = false,
    edge: Edge = Edge.None,
): Dealt {
    val dice = ScriptedDice(faces.toList())
    val result = ARENA_RULES.runFrame(DndFrame.ApplyHit(attacker, action, target, critical, edge), state, dice)
    return Dealt(result.events, faces.take(faces.size - dice.left.size))
}

/** [amount] damage of [type] the [actor] took, as the log keeps it, leaving it [failures] Death Saving Throws failed. */
fun damagedBy(
    actor: ActorId,
    amount: Int,
    type: DamageType,
    critical: Boolean = false,
    massive: Boolean = false,
    failures: Int? = null,
): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(actor, amount, critical, massive, type, failures?.let { Actor.DeathSaves(0, it) }))

fun downed(actor: ActorId): Occurrence<DndEvent> = Occurrence.Told(NarrativeEvent.ActorDowned(actor))

fun defeated(actor: ActorId): Occurrence<DndEvent> = Occurrence.Told(NarrativeEvent.ActorDefeated(actor))

/** The mark Savage Attacker leaves on [actor] for the rest of its turn. */
fun savageAttackerUsed(actor: ActorId): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.OncePerTurnUsed(actor, SAVAGE_ATTACKER_MARK))

val SAVAGE_ATTACKER_MARK = Actor.TurnMark.of("savage-attacker")

fun healedBy(actor: ActorId, amount: Int): Occurrence<DndEvent> = Occurrence.Own(DndEvent.Healed(actor, amount))

/** [attacker]'s hit with [action] on [target] rolled and dealt at once, as a hit no one lessens is. */
internal fun DndState.hit(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    critical: Boolean,
    edge: Edge,
    withoutModifier: Boolean,
    slot: Spell.Level?,
    type: DamageType?,
    rulebook: Rulebook,
    dice: Dice,
): Struck {
    val frame = DndFrame.ApplyHit(attacker, action, target, critical, edge, withoutModifier, slot, type = type)
    return hitDealt(frame, hitRolled(frame, rulebook, dice), rulebook, dice)
}
