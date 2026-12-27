package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored

// What an encounter's monsters were as the party ran from its fight, as a save holds it: each still standing under its
// id, and the ids of those still to arrive, each once.

/** Each encounter's retreat under the encounter's id. */
internal fun retreats(retreats: Map<Encounter.Id, Retreat>): Stored.Record =
    fieldsOf(*retreats.entries.map { (encounter, retreat) -> encounter.value to retreat.stored }.toTypedArray())

/** Each encounter's retreat in the record under [key], none when there is none. */
internal fun Fields.retreats(key: String): Map<Encounter.Id, Retreat> =
    mapOrNull(key, Encounter::Id, Item.record { it.retreat() }).orEmpty()

internal val Retreat.stored: Stored.Record
    get() = fieldsOf(
        "standing" to fieldsOf(*standing.entries.map { (actor, foe) -> actor.value to foe.stored }.toTypedArray()),
        "toArrive" to texts(toArrive.map { it.value }),
    )

internal fun Fields.retreat(): Retreat {
    val toArrive = list("toArrive", Item.value(::storedActorId))
    require(toArrive.distinct() == toArrive) { "A monster still to arrive is listed once" }
    return Retreat(map("standing", ::storedActorId, Item.record { it.foe() }), toArrive.toSet())
}

private val Retreat.Foe.stored: Stored.Record
    get() = fieldsOf(
        "hp" to hp.stored,
        "tempHp" to tempHp.stored,
        "spent" to spent.stored,
        "effects" to objects(effects) { it.stored },
        "exhaustion" to exhaustion.levels.stored,
    )

private fun Fields.foe(): Retreat.Foe = Retreat.Foe(
    whole("hp"),
    whole("tempHp"),
    spent("spent"),
    list("effects", Item.record { it.activeEffect() }),
    Actor.Exhaustion.of(whole("exhaustion")),
)
