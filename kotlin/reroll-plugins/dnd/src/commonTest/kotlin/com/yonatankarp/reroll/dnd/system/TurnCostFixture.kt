package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// What the creature whose turn it is pays as it takes a choice: each part of its turn it spends and each move it pays
// with, written with its place among the events the choice gives.

/** The goblin beside the player on the field ([aField]), to its east. */
val A_GOBLIN_BESIDE: Pair<Actor, Square> = goblin(GOBLIN) to Square(5, 7)

/** The field's turn with [player] in the fighter's place, the goblin beside it, and [others]. */
fun aFieldFor(player: Actor, vararg others: Pair<Actor, Square>): DndState {
    val field = aField(A_GOBLIN_BESIDE, *others)
    return DndState(field.actors.values.map { if (it.id == ActorId.PLAYER) player else it }, field.gold, field.difficulty, field.combat)
}

/** [pregen] as the player, just chosen. */
fun thePregen(pregen: Pregen): Actor = aRunAs(pregen).player

/** What [payer] pays in [events]: each part of its turn spent, as "place:part", and each move, as "place:moved feet of all". */
fun paidIn(events: List<Occurrence<DndEvent>>, payer: ActorId): List<String> = events.mapIndexedNotNull { place, occurrence ->
    val event = (occurrence as? Occurrence.Own)?.event
    val spent = (event as? DndEvent.BudgetSpent)?.takeIf { it.actor == payer }
    val moved = (event as? DndEvent.Moved)?.takeIf { it.actor == payer }
    spent?.let { "$place:${it.part}" } ?: moved?.let { "$place:moved ${it.feet} of ${events.size}" }
}

/** Each choice the turn going on offers, by its option, with what its creature pays as it takes it ([paidIn]). */
fun DndState.paidForEachChoice(): Map<String, List<String>> {
    val decision = requireNotNull(THE_RULES.nextDecision(this)) { "No turn" }
    val turn = requireNotNull(decision.resume as? TurnOf) { "Not a turn: ${decision.id}" }
    return turn.choices.associate { choice -> choice.option.id.value to paidFor(DndFrame.TakeAction(decision.actor, choice), decision.actor) }
}

/** What [payer] pays as [frame] runs in this fight ([paidIn]), on dice that show 1 whatever is rolled. */
fun DndState.paidFor(frame: DndFrame, payer: ActorId = ActorId.PLAYER): List<String> =
    paidIn(THE_RULES.runFrame(frame, this, ScriptedDice(List(40) { 1 })).events, payer)
