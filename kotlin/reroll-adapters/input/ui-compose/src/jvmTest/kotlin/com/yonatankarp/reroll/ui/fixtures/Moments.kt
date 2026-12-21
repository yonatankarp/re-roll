package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed

/** The goblin ambush's painting of the camp in the pines. */
val CAMP_PAINTED = PicturePath.of("plugins/adventures/goblin-ambush/assets/camp.webp")

/** The goblin ambush's painting of the fight on the road. */
val FIGHT_PAINTED = PicturePath.of("plugins/adventures/goblin-ambush/assets/fight.webp")

const val THE_FIND_READS = "Under the last goblin's cloak is a pouch, heavier than it looks."
const val THE_CAMP_READS = "The fire burns low under the pines. A peddler's mule dozes by its cart, and the road is quiet."
const val THE_FIGHT_READS = "The goblins come over the rocks, and the old road rings with steel."
const val THE_REST_READS = "The party sits by the fire a while, binding cuts and catching its breath."

/** What the old game labelled the one option of a find's decision, `done`, which the recordings of a find do not hold. */
const val CARRY_ON = "Carry on"

/** The one choice of a find, going on from it. */
val CARRYING_ON = ChoiceGroup.Choice(Option.Id("done"), CARRY_ON, null)

/** A walk standing where the treasure recorded as [recorded] is found, asking what it asked, its one choice going on. */
fun aWalkAtTheFind(recorded: String = "card-treasure"): Walk = RecordedView.of(recorded).let { found ->
    aWalkAt(THE_FIND_READS, FIGHT_PAINTED, listOf(ChoiceGroup(null, listOf(CARRYING_ON))), prompt = found.decision.prompt).copy(card = found.card)
}

/**
 * A walk standing at Tam's stall as recorded as [recorded], the camp around it, asking what it asked. The decision's choices, which the
 * recordings do not hold, are each ware that can be traded, as "Buy Dagger" or "Sell Shortbow", and "Leave"; what the
 * last answer [told] follows the scene's words.
 */
fun aWalkAtTamsStall(recorded: String = "shop", told: List<String> = emptyList()): Walk {
    val shop = RecordedView.of(recorded).shop
    val wares = shop.buy.mapNotNull { ware -> ware.option?.let { ChoiceGroup.Choice(it, "Buy ${ware.name}", null) } } +
        shop.sell.mapNotNull { ware -> ware.option?.let { ChoiceGroup.Choice(it, "Sell ${ware.name}", null) } }
    val choices = listOf(ChoiceGroup(null, wares + ChoiceGroup.Choice(shop.leave, "Leave", null)))
    return aWalkAt(THE_CAMP_READS, CAMP_PAINTED, choices, told = told, prompt = RecordedView.of(recorded).decision.prompt).copy(shop = shop)
}

/**
 * A walk standing at the level's choice recorded as [recorded], in the fight it was gained in, asking what it asked. The
 * decision's choices, which the recordings do not hold, are its picks under their labels.
 */
fun aWalkAtTheLevel(recorded: String = "level-up-skill"): Walk {
    val creation = RecordedView.of(recorded).creation
    val picks = creation.choices.map { ChoiceGroup.Choice(it.option, it.label, null) }
    return aWalkAt(THE_FIGHT_READS, FIGHT_PAINTED, listOf(ChoiceGroup(null, picks)), prompt = RecordedView.of(recorded).decision.prompt).copy(creation = creation)
}

/** A walk standing at the camp as recorded: its choices beside the party there. */
fun aWalkAtTheCamp(): Walk {
    val camp = RecordedView.of("camp")
    return aWalkAt(THE_CAMP_READS, CAMP_PAINTED, camp.choices, camp.party)
}

/** A walk standing in the short rest as recorded: what it asks, its choices, finishing or changing gear, beside the run's party. */
fun aWalkInTheShortRest(): Walk = RecordedView.of("short-rest").let { aWalkAt(THE_REST_READS, CAMP_PAINTED, it.choices, prompt = it.decision.prompt) }

/**
 * A walk of one stop, whose scene [reads] so under [painting], offering [choices], with [party] beside it: by default
 * the party of the recorded run at its camp, Corin Vale's, since the other moments' recordings do not hold one. Its
 * decision asks [prompt], or the scene's words, as a scene's own decision does.
 */
private fun aWalkAt(
    reads: String,
    painting: PicturePath,
    choices: List<ChoiceGroup>,
    party: List<Sheet> = RecordedView.of("camp").party,
    told: List<String> = emptyList(),
    prompt: String? = null,
): Walk {
    val lines = listOf(Line(Line.Kind.Scene, reads)) + told.map { Line(Line.Kind.Event, it) }
    return Walk(mapOf(HERE to Stop(reads, lines, choices, picture = painting, prompt = prompt)), Seed("1"), HERE, party)
}

private const val HERE = "here"
