package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.battlemap.Placement
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored

// What a fight is set out on, as a save holds it both in the fight going on and in the event that began it: the grid
// and where everyone stood, the ground, the picture its map is cropped from, what the adventure planned for its end,
// its loot, the party's share of damage, and what the encounter said of how it goes on.

internal val GridSize.stored: Stored.Record get() = fieldsOf("width" to width.stored, "height" to height.stored)

/** A grid of no more squares than the largest battlemap's. */
internal fun Fields.grid(): GridSize = GridSize(whole("width"), whole("height")).also {
    require(it.width.toLong() * it.height <= MOST_SQUARES) { "A grid of ${it.width} by ${it.height} squares is larger than any fight's" }
}

// shortcut: a saved grid holds at most the largest battlemap's squares (60 by 60), so a damaged save can't hold one too
// large to reckon sight and cover over; a fight set out with no map is at most 14 squares across and reaches that only
// past about 1,500 monsters. Raise it when a map or an encounter is larger.

/** The squares along a side of the largest battlemap. */
internal const val LARGEST_MAP_SIDE = 60

private const val MOST_SQUARES = LARGEST_MAP_SIDE * LARGEST_MAP_SIDE

internal val Placement.stored: Stored.Record
    get() = fieldsOf(
        "grid" to grid.stored,
        "positions" to objects(positions.entries) { (actor, square) -> fieldsOf("actor" to actor.value.stored, "square" to square.stored) },
    )

internal fun Fields.placement(): Placement {
    val grid = record("grid") { it.grid() }
    val positions = list("positions", Item.record { it.value("actor", ::storedActorId) to it.record("square") { square -> square.square() } })
    return requireNotNull(Placement.parse(grid, positions.toMap())) { "A creature stands off the grid" }
}

internal val Terrain.stored: Stored.Record
    get() = fieldsOf(
        "grid" to grid.stored,
        "walls" to squares(walls.squares),
        "openCorners" to objects(walls.openCorners) { fieldsOf("x" to it.x.stored, "y" to it.y.stored) },
        "difficult" to squares(difficult),
        "half" to squares(half),
        "threeQuarters" to squares(threeQuarters),
        "dim" to squares(dim),
        "dark" to squares(dark),
        // Written only under the sky in daylight, so a save of ground fought on otherwise reads as it always did.
        "sunlight" to true.stored.takeIf { sunlit },
        // Written only where the map has water, so a save of dry ground reads as it always did.
        "shallow" to squares(shallow).takeIf { shallow.isNotEmpty() },
        "deep" to squares(deep).takeIf { deep.isNotEmpty() },
    )

internal fun Fields.terrain(): Terrain = Terrain(
    record("grid") { it.grid() },
    Walls(squares("walls").toSet(), list("openCorners", Item.record { Walls.Corner(it.whole("x"), it.whole("y")) }).toSet()),
    squares("difficult").toSet(),
    squares("half").toSet(),
    squares("threeQuarters").toSet(),
    squares("dim").toSet(),
    squares("dark").toSet(),
    truthOrNull("sunlight") ?: false,
    listOrNull("shallow", Item.record { it.square() }).orEmpty().toSet(),
    listOrNull("deep", Item.record { it.square() }).orEmpty().toSet(),
)

/** An object on a fight's map as it began the fight: what it is, with no Hit Points lost. */
internal val MapObject.stored: Stored.Record get() = storedWith(hp = null)

/** An object on a fight's map going on, with the Hit Points it has left. */
internal val Combat.Thing.stored: Stored.Record get() = of.storedWith(hp)

private fun MapObject.storedWith(hp: Int?): Stored.Record = fieldsOf(
    "id" to id.value.stored,
    "at" to squares(at),
    "ac" to ac.stored,
    "hp" to hp?.stored,
    "maxHp" to maxHp.stored,
    "immune" to texts(immune.map { it.name }),
    "resists" to texts(resists.map { it.name }),
    "vulnerable" to texts(vulnerable.map { it.name }),
    "threshold" to threshold?.stored,
    "fills" to fills.stored,
    "burst" to burst?.stored,
    "name" to name?.stored,
    "door" to door?.name?.stored,
    "forceDc" to forceDc?.value?.stored,
)

private val MapObject.Burst.stored: Stored.Record
    get() = fieldsOf(
        "radius" to radius.stored,
        "save" to save.name.stored,
        "dc" to dc.value.stored,
        "damage" to damage.stored,
        "type" to type.name.stored,
        "half" to half.stored,
    )

private fun Fields.burst(): MapObject.Burst = MapObject.Burst(
    whole("radius"),
    value("save", ::ability),
    dc("dc"),
    value("damage", DiceExpression::parse),
    value("type") { named(DamageType.entries, it) },
    truth("half"),
)

internal fun Fields.mapObject(): MapObject = MapObject(
    value("id") { it.takeIf(String::isNotBlank)?.let(MapObject::Id) },
    squares("at").toSet(),
    whole("ac"),
    whole("maxHp"),
    damageTypes("immune"),
    damageTypes("resists"),
    damageTypes("vulnerable"),
    wholeOrNull("threshold"),
    truth("fills"),
    recordOrNull("burst") { it.burst() },
    valueOrNull("name") { it.takeIf(String::isNotBlank) },
    valueOrNull("door") { named(MapObject.Door.entries, it) },
    wholeOrNull("forceDc")?.let(Dc::of),
)

internal fun Fields.thing(): Combat.Thing = Combat.Thing(mapObject(), whole("hp"))

private fun Fields.damageTypes(key: String): Set<DamageType> = list(key, Item.value { named(DamageType.entries, it) }).toSet()

internal val Picture.stored: Stored.Record
    get() = fieldsOf(
        "image" to image.stored,
        "crop" to fieldsOf("x" to crop.x.stored, "y" to crop.y.stored, "width" to crop.width.stored, "height" to crop.height.stored),
        "columns" to columns.stored,
        "rows" to rows.stored,
    )

internal fun Fields.picture(): Picture = Picture.of(
    text("image"),
    record("crop") { Picture.Crop(it.whole("x"), it.whole("y"), it.whole("width"), it.whole("height")) },
    whole("columns"),
    whole("rows"),
)

internal val Encounter.Options.stored: Stored.Record
    get() = fieldsOf(
        "canFlee" to canFlee.stored,
        "standOffWins" to standOffWins.stored,
        "defeatContinues" to defeatContinues.stored,
    )

internal fun Fields.options(): Encounter.Options =
    Encounter.Options(truth("canFlee"), truth("standOffWins"), truth("defeatContinues"))

internal val DndEncounter.Loot.stored: Stored.Record get() = fieldsOf("gold" to gold.stored, "items" to texts(items))

/** A fight's loot, each of its items read by [item]. */
internal fun Fields.loot(item: (String) -> ContentId?): DndEncounter.Loot = DndEncounter.Loot(coins("gold"), list("items", Item.value(item)))

/** Coins are written as the copper they come to. */
internal val Coins.stored: Stored.Whole get() = copper.stored

/** The coins under [key], written as the copper they come to. */
internal fun Fields.coins(key: String): Coins = Coins.of(whole(key))

/** A share is written as the text of its fraction, which reads back as the very same number. */
internal val PartyShare.stored: Stored.Text get() = fraction.toString().stored

/** The share of damage under [key], or none when there is none. */
internal fun Fields.partyShare(key: String): PartyShare? =
    valueOrNull(key) { text -> text.toDoubleOrNull()?.let(PartyShare::parse) }

/** A fight's plan, as nothing when it holds nothing, so a fight that goes as every fight does is written as before. */
internal val FightPlan.stored: Stored.Record?
    get() = if (isEmpty) {
        null
    } else {
        fieldsOf(
            "arrivals" to objects(arrivals) {
                fieldsOf(
                    "arrives" to it.arrives.stored, "actor" to it.actor.value.stored, "monster" to it.monster.toString().stored,
                    "at" to it.at?.stored,
                    // Written only for one arriving at a count, so a save of other arrivals reads as it always did.
                    "behind" to texts(it.behind.map { actor -> actor.value }).takeIf { _ -> it.behind.isNotEmpty() },
                )
            },
            "breaks" to objects(breaks.entries) { (actor, breaks) ->
                fieldsOf("actor" to actor.value.stored, "flees" to breaks.flees?.stored, "surrenders" to breaks.surrenders?.stored)
            },
            "endings" to objects(endings) { fieldsOf("actors" to texts(it.actors.map { actor -> actor.value }), "falls" to it.falls.stored) },
        )
    }

/** A fight's plan, each monster still to arrive by its stat block, read by [monster]. */
internal fun Fields.plan(monster: (String) -> Monster.Id?): FightPlan = FightPlan(
    list(
        "arrivals",
        Item.record {
            FightPlan.Arrival(
                it.record("arrives") { a -> a.oneOf(ARRIVES) }, it.value("actor", ::storedActorId), it.value("monster", monster),
                it.recordOrNull("at") { at -> at.square() }, it.listOrNull("behind", Item.value(::storedActorId)).orEmpty().toSet(),
            )
        },
    ),
    list(
        "breaks",
        Item.record {
            it.value("actor", ::storedActorId) to FightPlan.Breaks(it.recordOrNull("flees") { b -> b.oneOf(BREAKS) }, it.recordOrNull("surrenders") { b -> b.oneOf(BREAKS) })
        },
    ).toMap(),
    list("endings", Item.record { FightPlan.Ending(it.list("actors", Item.value(::storedActorId)), it.whole("falls")) }),
)

// An arrival in a round writes the round, at a count in one the round and the count too; one once a creature is
// Bloodied, that creature's monster.
private val Arrives.stored: Stored.Record
    get() = when (this) {
        is Arrives.Round -> tagged("round", "round" to round.stored)
        is Arrives.Count -> tagged("count", "round" to round.stored, "count" to count.stored)
        is Arrives.Bloodied -> tagged("bloodied", "monster" to monster.toString().stored)
    }

private val ARRIVES: Map<String, (Fields) -> Arrives> = mapOf(
    "round" to { fields -> Arrives.Round(fields.whole("round")) },
    "count" to { fields -> Arrives.Count(fields.whole("round"), fields.whole("count")) },
    "bloodied" to { fields -> Arrives.Bloodied(fields.value("monster", ContentId::parse)) },
)

// A break kept for a whole line writes so; one kept for each monster alone writes nothing of it.
private val Break.stored: Stored.Record
    get() {
        val group = "group" to true.stored.takeIf { group }
        return when (this) {
            is Break.Bloodied -> tagged("bloodied", group)
            is Break.AtHp -> tagged("hp", "hp" to hp.stored, group)
            is Break.Falls -> tagged("falls", "monsters" to texts(monsters), "count" to count.stored, group)
            is Break.Destroyed -> tagged("destroyed", "objects" to texts(objects.map { it.value }), "count" to count.stored, group)
        }
    }

private val Fields.group: Boolean get() = truthOrNull("group") ?: false

private val BREAKS: Map<String, (Fields) -> Break> = mapOf(
    "bloodied" to { fields -> Break.Bloodied(fields.group) },
    "hp" to { fields -> Break.AtHp(fields.whole("hp"), fields.group) },
    "falls" to { fields -> Break.Falls(fields.list("monsters", Item.value(ContentId::parse)), fields.whole("count"), fields.group) },
    "destroyed" to { fields ->
        val objects = fields.list("objects", Item.value { it.takeIf(String::isNotBlank)?.let(MapObject::Id) })
        Break.Destroyed(objects, fields.whole("count"), fields.group)
    },
)
