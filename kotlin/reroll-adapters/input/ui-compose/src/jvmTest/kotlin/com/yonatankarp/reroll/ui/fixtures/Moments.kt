package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed
import org.jetbrains.compose.resources.decodeToImageBitmap
import java.nio.file.Path
import kotlin.io.path.readBytes

/** The goblin ambush's painting of the camp in the pines. */
val CAMP_PAINTING: ImageBitmap = paintingOf("camp.webp")

/** The goblin ambush's painting of the fight on the road. */
val FIGHT_PAINTING: ImageBitmap = paintingOf("fight.webp")

const val THE_FIND_READS = "Under the last goblin's cloak is a pouch, heavier than it looks."
const val THE_CAMP_READS = "The fire burns low under the pines. A peddler's mule dozes by its cart, and the road is quiet."
const val THE_FIGHT_READS = "The goblins come over the rocks, and the old road rings with steel."
const val THE_REST_READS = "The party sits by the fire a while, binding cuts and catching its breath."

/** What the old game labelled the one option of a find's decision, `done`, which the recordings of a find do not hold. */
const val CARRY_ON = "Carry on"

/** The one choice of a find, going on from it. */
val CARRYING_ON = ChoiceGroup.Choice(Option.Id("done"), CARRY_ON, null)

/** A walk standing where the treasure recorded as [recorded] is found, its one choice going on. */
fun aWalkAtTheFind(recorded: String = "card-treasure"): Walk =
    aWalkAt(THE_FIND_READS, listOf(ChoiceGroup(null, listOf(CARRYING_ON)))).copy(card = RecordedView.of(recorded).card)

/** A walk standing at Tam's stall as recorded as [recorded], the camp around it. */
fun aWalkAtTamsStall(recorded: String = "shop"): Walk = aWalkAt(THE_CAMP_READS).copy(shop = RecordedView.of(recorded).shop)

/** A walk standing at the level's choice recorded as [recorded], in the fight it was gained in. */
fun aWalkAtTheLevel(recorded: String = "level-up-skill"): Walk = aWalkAt(THE_FIGHT_READS).copy(creation = RecordedView.of(recorded).creation)

/** A walk standing at the camp as recorded: its choices, and the party as it was then. */
fun aWalkAtTheCamp(): Walk = RecordedView.of("camp").let { aWalkAt(THE_CAMP_READS, it.choices, it.party) }

/** A walk standing in the short rest as recorded: its choices, finishing or changing gear; no party was recorded there. */
fun aWalkInTheShortRest(): Walk = aWalkAt(THE_REST_READS, RecordedView.of("short-rest").choices)

/** A walk of one stop, whose scene [reads] so, offering [choices], with [party] beside it. */
private fun aWalkAt(reads: String, choices: List<ChoiceGroup> = emptyList(), party: List<Sheet> = listOf(ASH, WREN)): Walk =
    Walk(mapOf(HERE to Stop(reads, listOf(Line(Line.Kind.Scene, reads)), choices)), Seed("1"), HERE, party)

private const val HERE = "here"

private fun paintingOf(name: String): ImageBitmap =
    Path.of(requireNotNull(System.getProperty("reroll.repository"))).resolve("plugins/adventures/goblin-ambush/assets/$name").readBytes()
        .decodeToImageBitmap()
