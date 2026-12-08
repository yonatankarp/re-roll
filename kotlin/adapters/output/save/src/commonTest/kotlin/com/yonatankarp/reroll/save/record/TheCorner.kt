package com.yonatankarp.reroll.save.record

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.save.record.Stored.Listed
import com.yonatankarp.reroll.save.record.Stored.Record
import com.yonatankarp.reroll.save.record.Stored.Text
import com.yonatankarp.reroll.save.record.Stored.Truth
import com.yonatankarp.reroll.save.record.Stored.Whole

/** The bell of a round of a bout, which rings from the first round on. */
internal data class Bell(val round: Int) {
    init {
        require(round >= 1) { "The first round is round 1" }
    }
}

/** A bell as its record reads. */
internal fun bell(fields: Fields) = Bell(fields.whole("round"))

/** An actor named by a text that names one. */
internal fun actor(text: String) = text.takeIf { it.isNotBlank() }?.let(::ActorId)

/**
 * A boxer's corner as a save stores it: who seconds it, the breath left, the purse, whether the boxer is fresh, the
 * bell, the rounds fought, and the cheers each actor gave.
 */
internal val theCorner: Record = Record(
    mapOf(
        "second" to Text("trainer"),
        "breath" to Whole(3),
        "purse" to Whole(9_007_199_254_740_991L),
        "fresh" to Truth(true),
        "bell" to Record(mapOf("round" to Whole(2))),
        "rounds" to Listed(listOf(Text("trainer"), Text("cutman"), Text("trainer"))),
        "cheers" to Record(mapOf("trainer" to Whole(2), "cutman" to Whole(-1))),
    ),
)

/** The corner with [held] under [key] in place of what it held there, or with nothing under it for none. */
internal fun theCornerWith(key: String, held: Stored?): Record =
    Record(theCorner.fields - key + listOfNotNull(held?.let { key to it }))

/** Every value but those [kept], each one a field reads as other than what it holds. */
internal fun everyValueBut(vararg kept: Stored): List<Stored?> = listOf(
    null, Text("3"), Whole(3), Truth(true), Listed(listOf(Whole(3))), Record(mapOf("round" to Whole(3))), Stored.None,
    Stored.Unreadable,
).filter { held -> kept.none { it::class == held?.let { it::class } } }
