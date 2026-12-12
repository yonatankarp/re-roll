package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.kernel.plugin.PluginId

const val THE_OLD_ROAD = "the-old-road"
const val MERE_LANE = "mere-lane"
const val THE_LIGHTHOUSE = "the-lighthouse"
const val THE_FERRY = "the-ferry"
const val THE_MILL = "the-mill"
const val THE_ORCHARD = "the-orchard"
const val THE_TOWER = "the-tower"
const val THE_WELL = "the-well"
const val THE_BRIDGE = "the-bridge"
const val SLATE_ROOFS = "slate-roofs"

/** Where the shipped adventures' covers are, which the tests' gallery holds. */
val OLD_ROAD_COVER = PicturePath.of("plugins/adventures/goblin-ambush/assets/cover.webp")
val MERE_LANE_COVER = PicturePath.of("plugins/adventures/haunted-house/assets/cover.webp")

/** A cover the gallery holds bytes for that are no picture. */
val TORN_COVER = PicturePath.of("plugins/adventures/the-tower/assets/cover.png")

/** A cover the gallery has nothing at. */
val LOST_COVER = PicturePath.of("plugins/adventures/the-well/assets/cover.png")

/** A cover the gallery fails to read, throwing. */
val JAMMED_COVER = PicturePath.of("plugins/adventures/the-bridge/assets/cover.png")

/** The cards of the tests' adventures, by id: two with the shipped covers, and the rest with levels or without. */
private val CARDS = listOf(
    AdventureCard(
        PluginId.of(THE_OLD_ROAD), "Ambush on the Old Road",
        "Something is wrong on the old road through the pines. A short first adventure, with a fight, for a new character.",
        null, OLD_ROAD_COVER,
    ),
    AdventureCard(
        PluginId.of(MERE_LANE), "The House on Mere Lane",
        "The house on Mere Lane has a caretaker, a cellar door and footsteps where there should be none. A short tale of dread and secrets.",
        null, MERE_LANE_COVER,
    ),
    AdventureCard(PluginId.of(THE_LIGHTHOUSE), "The Lighthouse at Gull Point", "The lamp has gone dark.", "1-3", null),
    AdventureCard(PluginId.of(THE_FERRY), "The Last Ferry", null, "2-4", null),
    AdventureCard(PluginId.of(THE_MILL), "Flour and Fire at the Mill", "Smoke over the river.", null, null),
    AdventureCard(PluginId.of(THE_ORCHARD), "The Orchard's Secret", null, null, null),
    AdventureCard(PluginId.of(THE_TOWER), "A Tower of Glass", null, null, TORN_COVER),
    AdventureCard(PluginId.of(THE_WELL), "Down the Old Well", null, null, LOST_COVER),
    AdventureCard(PluginId.of(THE_BRIDGE), "The Broken Bridge", null, null, JAMMED_COVER),
    // A blurb that a desktop's card in a row of two sets on two lines, and on one were it as wide as the whole card.
    AdventureCard(PluginId.of(SLATE_ROOFS), "Slate Roofs", "Rain on the slate roofs and a lamp", null, null),
).associateBy { it.id.value }

/** The card of the tests' adventure [id]. */
fun cardOf(id: String): AdventureCard = CARDS.getValue(id)

/** The title of the tests' adventure [id]. */
fun titleOf(id: String): String = cardOf(id).title

/** The game's own listing of the adventures on a bookcase holding [adventures], by id, its roots [outside] never read. */
fun aShelfOf(vararg adventures: String, outside: List<String> = emptyList()): ListAdventures =
    ListAdventuresService(Bookcase(adventures.map(::cardOf), outside = outside))
