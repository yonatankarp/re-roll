package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.progression.Xp
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.save.record.Stored

/**
 * The D&D state as a save holds it: its actors, written by [actors], the party's gold, the difficulty, the fight going
 * on, what each merchant has sold, the hours since the last Long Rest, the side caught unaware, the squares seen of
 * each picture, and the player's Experience Points. A fight whose order is not everyone in it once is refused.
 */
internal class StateRecords(private val actors: ActorRecords) {
    fun write(state: DndState): Stored.Record = fieldsOf(
        "actors" to objects(state.actors.values, actors::write),
        "gold" to state.gold.stored,
        "difficulty" to state.difficulty.name.stored,
        "combat" to state.combat?.stored,
        "shopBought" to objects(state.shopBought.entries) { (merchant, items) ->
            fieldsOf("merchant" to merchant.toString().stored, "items" to texts(items))
        },
        "sinceLongRest" to state.sinceLongRest?.stored,
        "surprise" to state.surprise?.name?.stored,
        "revealed" to objects(state.revealed.entries) { (picture, cells) ->
            fieldsOf("picture" to picture.toString().stored, "cells" to squares(cells))
        },
        "xp" to state.xp.value.stored,
    )

    fun read(fields: Fields): DndState = DndState(
        fields.list("actors", Item.record(actors::read)),
        fields.coins("gold"),
        fields.value("difficulty") { named(Difficulty.entries, it) },
        fields.recordOrNull("combat") { it.combat() },
        fields.list("shopBought", Item.record { it.value("merchant", Merchant::parse) to it.list("items", Item.value(ContentId::parse)) }).toMap(),
        fields.wholeOrNull("sinceLongRest"),
        fields.valueOrNull("surprise", ::side),
        fields.list("revealed", Item.record { it.value("picture", ::pictureId) to it.squares("cells").toSet() }).toMap(),
        Xp.of(fields.whole("xp")),
    ).also { state -> state.combat?.let { require(it.ordersEveryoneIn(state)) { "A fight's order is not everyone in it once" } } }
}

// Everyone rolls Initiative as a fight begins and no one joins later, so its order names each creature there once:
// every monster and every member of the party, but one already dead when it began, who never rolled.
private fun Combat.ordersEveryoneIn(state: DndState): Boolean =
    order.distinct() == order && order.all(state.actors::containsKey) &&
        state.actors.values.all { it.id in order || (it.side == Actor.Side.Party && it.isDead) }

internal fun pictureId(text: String): Picture.Id? = text.takeIf(String::isNotBlank)?.let(Picture::Id)

private val Combat.stored: Stored.Record
    get() = fieldsOf(
        "encounter" to encounter.value.stored,
        "order" to texts(order.map { it.value }),
        "index" to index.stored,
        "round" to round.stored,
        "placement" to placement.stored,
        "terrain" to terrain.stored,
        "options" to options.stored,
        "loot" to loot?.stored,
        "calmRounds" to calmRounds.stored,
        "moved" to fieldsOf(*moved.entries.map { (actor, feet) -> actor.value to feet.stored }.toTypedArray()),
        "partyShare" to partyShare?.stored,
        "dropped" to objects(dropped) {
            fieldsOf("item" to it.item.toString().stored, "at" to it.at.stored, "by" to it.by.value.stored)
        },
        "picture" to picture?.stored,
    )

private fun Fields.combat(): Combat = Combat(
    value("encounter", Encounter::Id),
    list("order", Item.value(::ActorId)),
    whole("index"),
    whole("round"),
    record("placement") { it.placement() },
    record("terrain") { it.terrain() },
    record("options") { it.options() },
    recordOrNull("loot") { it.loot() },
    whole("calmRounds"),
    map("moved", ::ActorId, Item.whole),
    partyShare("partyShare"),
    list("dropped", Item.record {
        Combat.Dropped(it.value("item", ContentId::parse), it.record("at") { at -> at.square() }, it.value("by", ::ActorId))
    }),
    recordOrNull("picture") { it.picture() },
)
