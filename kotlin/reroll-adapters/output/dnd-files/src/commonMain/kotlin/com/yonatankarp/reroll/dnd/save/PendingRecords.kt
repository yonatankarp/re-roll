package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Stored

// A condition the story left for the next fight, as a save holds it beside its bearer: the condition, and its source,
// rounds and repeated save only where it has them.

internal fun PendingCondition.written(): Array<Pair<String, Stored?>> = arrayOf(
    "condition" to condition.name.stored,
    "of" to of?.toString()?.stored,
    "rounds" to rounds?.stored,
    "repeats" to repeats?.stored,
)

internal fun Fields.pendingCondition(actor: ActorId, monster: (String) -> Monster.Id?): PendingCondition = PendingCondition(
    actor,
    value("condition", ::condition),
    valueOrNull("of", monster),
    wholeOrNull("rounds"),
    recordOrNull("repeats") { it.repeatedSave() },
)

/** A save made at the end of each of a creature's turns, as a save holds it: its worse condition only where it has one. */
internal val ActiveEffect.RepeatedSave.stored: Stored.Record
    get() = fieldsOf("ability" to ability.name.stored, "dc" to dc.value.stored, "worse" to worse?.name?.stored)

internal fun Fields.repeatedSave(): ActiveEffect.RepeatedSave =
    ActiveEffect.RepeatedSave(value("ability", ::ability), dc("dc"), valueOrNull("worse", ::condition))
