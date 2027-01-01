package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.progression.LevelUpHp
import com.yonatankarp.reroll.dnd.progression.Xp
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored

/**
 * The D&D state as a save holds it: its actors, written by [actors], the party's gold, the difficulty, how Hit Points
 * go up at a level (only when not the fixed value), the fight going on, what each merchant has sold, the hours since
 * the last Long Rest, the side caught unaware, the squares seen of each picture, the player's Experience Points, the
 * environmental effects the party is in, what each encounter's monsters were as the party ran from its fight, the
 * conditions the story left it for its next fight, the members the story set apart from it, how each companion
 * thinks of the player's choices and the loot held for the player's character while the party is split, each of the last six written
 * only when there are any. A fight whose order is not
 * everyone in it once, or that holds an enemy that is no monster or someone who is neither a character nor a monster,
 * is refused, and so is an approval kept for anyone but a companion.
 */
internal class StateRecords(private val actors: ActorRecords) {
    fun write(state: DndState): Stored.Record = fieldsOf(
        "actors" to objects(state.actors.values, actors::write),
        "gold" to state.gold.stored,
        "difficulty" to state.difficulty.name.stored,
        // Written only when the run doesn't take the fixed value.
        "levelUpHp" to state.levelUpHp.takeIf { it != LevelUpHp.Average }?.name?.stored,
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
        "ambient" to state.ambient.takeIf { it.isNotEmpty() }?.let(::texts),
        "retreats" to state.retreats.takeIf { it.isNotEmpty() }?.let(::retreats),
        "pending" to state.pending.takeIf { it.isNotEmpty() }?.let { pending ->
            objects(pending) { fieldsOf("actor" to it.actor.value.stored, *it.written()) }
        },
        "apart" to state.apart.takeIf { it.isNotEmpty() }?.let { apart -> texts(apart.map { it.value }) },
        "approval" to state.approval.takeIf { it.isNotEmpty() }?.let { approval ->
            objects(approval.entries) { (actor, by) -> fieldsOf("actor" to actor.value.stored, "by" to by.stored) }
        },
        "held" to state.held?.let { held ->
            fieldsOf("gold" to held.gold.stored, "items" to texts(held.items), "stowed" to texts(held.stowed))
        },
    )

    fun read(fields: Fields): DndState = DndState(
        fields.list("actors", Item.record(actors::read)),
        fields.coins("gold"),
        fields.value("difficulty") { named(Difficulty.entries, it) },
        fields.recordOrNull("combat") { it.combat(actors::item, actors::monster) },
        fields.list("shopBought", Item.record { it.value("merchant", Merchant::parse) to it.list("items", Item.value(ContentId::parse)) }).toMap(),
        fields.wholeOrNull("sinceLongRest"),
        fields.valueOrNull("surprise", ::side),
        fields.list("revealed", Item.record { it.value("picture", ::pictureId) to it.squares("cells").toSet() }).toMap(),
        Xp.of(fields.whole("xp")),
        fields.listOrNull("ambient", Item.value(ContentId::parse)).orEmpty(),
        fields.listOrNull("pending", Item.record { it.pendingCondition(it.value("actor", ::storedActorId), actors::monster) }).orEmpty(),
        fields.retreats("retreats"),
        fields.valueOrNull("levelUpHp") { named(LevelUpHp.entries, it) } ?: LevelUpHp.Average,
        apart = fields.listOrNull("apart", Item.value(::storedActorId)).orEmpty().toSet(),
        approval = fields.listOrNull("approval", Item.record { it.value("actor", ::storedActorId) to it.whole("by") }).orEmpty()
            .let { approval -> approval.toMap().also { require(it.size == approval.size) { "A companion's approval is kept twice" } } },
        // Loot held of nothing is no record the game writes, and is refused as it is built.
        held = fields.recordOrNull("held") { held ->
            DndState.Held(held.coins("gold"), held.list("items", Item.value(actors::item)), held.list("stowed", Item.value(actors::item)))
        },
    ).also {
        require(it.ordersEveryoneInItsFight) { "A fight's order is not everyone in it once" }
        require(it.fightsOnlyCharactersAndMonsters) { "A fight holds someone the rules have no numbers for" }
        require(it.approvesOnlyCompanions) { "An approval is kept for someone who is no companion" }
        require(it.plansOnlyItsMonsters) { "A fight's plan or lair names someone not among its monsters" }
        require(it.diedOnlyTheDead) { "A fight keeps a death for someone not a dead member of the party" }
        require(it.apartOnlyTheParty) { "Someone not of the party is set apart from it" }
        require(it.holdsOnlyWhileApart) { "Loot is held with no member of the party set apart" }
    }
}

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
        "plan" to plan.stored,
        "objects" to objects(objects) { it.stored },
        // Written only once a member of the party died in the fight.
        "died" to objects(died.entries) { (actor, round) -> fieldsOf("actor" to actor.value.stored, "round" to round.stored) }
            .takeIf { died.isNotEmpty() },
        "underwater" to true.stored.takeIf { underwater },
        "lair" to lair?.value?.stored,
    )

/** A fight going on, each item in it, dropped or its loot, read by [item], and each monster still to arrive by [monster]. */
private fun Fields.combat(item: (String) -> ContentId?, monster: (String) -> Monster.Id?): Combat = Combat(
    value("encounter", Encounter::Id),
    list("order", Item.value(::storedActorId)),
    whole("index"),
    whole("round"),
    record("placement") { it.placement() },
    record("terrain") { it.terrain() },
    record("options") { it.options() },
    recordOrNull("loot") { it.loot(item) },
    whole("calmRounds"),
    map("moved", ::storedActorId, Item.whole),
    partyShare("partyShare"),
    list(
        "dropped",
        Item.record {
            Combat.Dropped(it.value("item", item), it.record("at") { at -> at.square() }, it.value("by", ::storedActorId))
        },
    ),
    recordOrNull("picture") { it.picture() },
    recordOrNull("plan") { it.plan(monster) } ?: FightPlan.NONE,
    list("objects", Item.record { it.thing() }),
    listOrNull("died", Item.record { it.value("actor", ::storedActorId) to it.whole("round") }).orEmpty()
        .let { died -> died.toMap().also { require(it.size == died.size) { "A fight keeps a death twice" } } },
    truthOrNull("underwater") ?: false,
    valueOrNull("lair", ::storedActorId),
)
