package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.battlemap.Placement
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.save.record.Stored

// What a fight is set out on, as a save holds it both in the fight going on and in the event that began it: the grid
// and where everyone stood, the ground, the picture its map is cropped from, what the adventure planned for its end,
// its loot, and the party's share of damage.

internal val GridSize.stored: Stored.Record get() = fieldsOf("width" to width.stored, "height" to height.stored)

/** A grid of no more squares than the largest battlemap's. */
internal fun Fields.grid(): GridSize = GridSize(whole("width"), whole("height")).also {
    require(it.width.toLong() * it.height <= MOST_SQUARES) { "A grid of ${it.width} by ${it.height} squares is larger than any fight's" }
}

// shortcut: a saved grid holds at most the largest battlemap's squares (60 by 60), so a damaged save can't hold one too
// large to reckon sight and cover over; a fight set out with no map is at most 14 squares across and reaches that only
// past about 1,500 monsters. Raise it when a map or an encounter is larger.
private const val MOST_SQUARES = 60 * 60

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
)

internal val Picture.stored: Stored.Record get() = fieldsOf("id" to id.toString().stored, "corner" to corner.stored)

internal fun Fields.picture(): Picture =
    Picture(value("id") { it.takeIf(String::isNotBlank)?.let(Picture::Id) }, record("corner") { it.square() })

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
