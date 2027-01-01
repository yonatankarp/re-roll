package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Icon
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

/** The label of the one option of a find's decision, `done`, which the recordings of a find do not hold. */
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

/**
 * A walk standing at a spell to prepare in place of one prepared, asking what the rule system asks, the recorded level's
 * spell cards drawn under the Spellbook heading with the words that name the spell replaced.
 */
fun aWalkAtTheSpellbook(): Walk {
    val spells = RecordedView.of("level-up-spell").creation.choices
    val creation = Creation(emptyList(), "Spellbook", PREPARING_IN_PLACE, spells, emptyList(), emptyList(), emptyList(), null, null, emptyList(), null)
    val picks = spells.map { ChoiceGroup.Choice(it.option, it.label, null) }
    return aWalkAt(THE_CAMP_READS, CAMP_PAINTED, listOf(ChoiceGroup(null, picks)), prompt = PREPARING_FROM_THE_BOOK).copy(creation = creation)
}

/** What the rule system asks of a spell to prepare from the spellbook. */
const val PREPARING_FROM_THE_BOOK = "Prepare a spell from your spellbook."

/** The words under the Spellbook heading naming the spell a replacement takes the place of. */
const val PREPARING_IN_PLACE = "Prepare in place of Magic Missile."

/** What the rule system asks once the night is slept through, whether to change the prepared spells. */
const val CHANGING_PREPARED = "Change your prepared spells?"

/** A walk at the camp once the night is slept through, asking whether to keep the prepared spells, under the rest's card. */
fun aWalkAskingToChange(): Walk {
    val choices = listOf(
        ChoiceGroup.Choice(Option.Id("keep"), "Keep my prepared spells", null),
        ChoiceGroup.Choice(Option.Id("replace:srd52:spell/magic-missile"), "Replace Magic Missile", null),
    )
    return aWalkAt(THE_CAMP_READS, CAMP_PAINTED, listOf(ChoiceGroup(null, choices)), prompt = CHANGING_PREPARED).copy(card = THE_LONG_REST_TAKEN)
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

/** A row of the camp's party as a moment tells of them, under their own name. */
private fun aMember(name: String, figure: String?, gain: Int?, note: String?, mark: Icon? = null, heading: String = name) =
    Card.Member(name, heading, figure, gain, note, mark)

/** The party at the camp once it has taken a short rest, what each healed, the Hit Dice spent and left and what came back. */
val THE_SHORT_REST_TAKEN = Card.of(
    "Short rest", Card.Icon.ShortRest, "1 hour",
    listOf(
        aMember("Corin Vale", "14 of 14 HP", 5, "1 Hit Die spent (d6), 1 of 2 left"),
        aMember("Tobin", "20 of 20 HP", null, "2 of 2 Hit Dice left (d10)"),
        aMember("Bram", "19 of 19 HP", 6, "1 Hit Die spent (d8), 1 of 2 left · Channel Divinity back, 2 of 2 uses"),
        aMember("Oren", "20 of 20 HP", null, "2 of 2 Hit Dice left (d10)"),
    ),
)

/** The party at the camp after a short rest that found Tobin at 0 Hit Points, who gained nothing from it, after the rest. */
val THE_SHORT_REST_WITH_ONE_DOWN = Card.of(
    "Short rest", Card.Icon.ShortRest, "1 hour",
    listOf(
        aMember("Corin Vale", "14 of 14 HP", 5, "1 Hit Die spent (d6), 1 of 2 left"),
        aMember("Bram", "19 of 19 HP", 6, "1 Hit Die spent (d8), 1 of 2 left · Channel Divinity back, 2 of 2 uses"),
        aMember("Oren", "20 of 20 HP", null, "2 of 2 Hit Dice left (d10)"),
        aMember("Tobin", "0 of 20 HP", null, "Gained nothing from the rest at 0 HP"),
    ),
)

/** The party at the camp once it has slept the night through, what the night healed and what came back. */
val THE_LONG_REST_TAKEN = Card.of(
    "Long rest", Card.Icon.LongRest, "8 hours",
    listOf(
        aMember("Corin Vale", "14 of 14 HP", 5, "2 spell slots back, 3 of 3"),
        aMember("Tobin", "20 of 20 HP", null, null),
        aMember("Bram", "19 of 19 HP", 7, "1 Hit Die back, 2 of 2 · 2 spell slots back, 3 of 3"),
        aMember("Oren", "20 of 20 HP", 3, null),
    ),
)

/** The party at the camp gone up to level 3, what each level gave and what the game picked for the companions. */
val THE_PARTY_LEVELLED = Card.of(
    "Level up!", null, null,
    listOf(
        aMember("Corin Vale", null, null, "Wizard · 20 Hit Points · Evoker, 2 level 2 spell slots", Icon.PointedHat, "Corin Vale reaches level 3"),
        aMember("Tobin", null, null, "Paladin · 29 Hit Points · Channel Divinity, Oath of Devotion", Icon.Helm, "Tobin reaches level 3"),
        aMember("Bram", null, null, "Cleric · 27 Hit Points · Life Domain, 2 level 2 spell slots", Icon.Sun, "Bram reaches level 3"),
        aMember("Oren", null, null, "Ranger · 29 Hit Points · Hunter, 3 level 1 spell slots", Icon.Bow, "Oren reaches level 3"),
    ),
    fanfare = true,
)

/** The player's own level taken by their last pick, after the party's: shown plainly, the fanfare heard already. */
val THE_PLAYER_LEVELLED = Card.of(
    "Level up!", null, null,
    listOf(aMember("Corin Vale", null, null, "Wizard · 20 Hit Points · Evoker, 2 level 2 spell slots", Icon.PointedHat, "Corin Vale reaches level 3")),
)

/** A walk standing at the camp as recorded, with [moment] above its choices. */
fun aWalkAtTheCampAfter(moment: Card): Walk = aWalkAtTheCamp().copy(card = moment)

/**
 * The party gone up to level 2 while the player, Corin Vale, makes their level's [nth] pick, choosing [what]: the
 * companions done. Only the first pick is a fanfare, the one that comes with the level.
 */
fun theLevelBeingPicked(what: String = "a skill", nth: Int = 0): Card = Card.of(
    "Level up!", null, null,
    listOf(
        Card.Member("Corin Vale", "Corin Vale reaches level 2", null, null, "Wizard · choosing $what", Icon.PointedHat, Card.Member.Step.Choosing),
        Card.Member("Tobin", "Tobin reaches level 2", null, null, "Paladin · 20 Hit Points · Fighting Style, Paladin\u2019s Smite, Defense, Detect Magic", Icon.Helm, Card.Member.Step.Done),
        Card.Member("Bram", "Bram reaches level 2", null, null, "Cleric · 17 Hit Points · Channel Divinity, Detect Magic, 3 level 1 spell slots", Icon.Sun, Card.Member.Step.Done),
        Card.Member("Oren", "Oren reaches level 2", null, null, "Ranger · 20 Hit Points · Deft Explorer, Fighting Style, Archery, Goodberry", Icon.Bow, Card.Member.Step.Done),
    ),
    fanfare = nth == 0,
)

/**
 * The party gone up two levels at once while the player, Corin Vale, picks for the second: their first level's row done,
 * the second's choosing, the companions done.
 */
fun theSecondLevelBeingPicked(): Card = theLevelBeingPicked().let { card ->
    val hero = card.members.first()
    val second = hero.copy(heading = "Corin Vale reaches level 3")
    Card.of(card.title, card.icon, card.aside, listOf(hero.copy(step = Card.Member.Step.Done), second) + card.members.drop(1), card.fanfare)
}

/** A walk at the level's recorded pick, as [recorded], with [card] beside it. */
fun aWalkAtTheLevelPicked(card: Card = theLevelBeingPicked(), recorded: String = "level-up-skill"): Walk = aWalkAtTheLevel(recorded).copy(card = card)

/** A walk at the camp after [THE_SHORT_REST_WITH_ONE_DOWN], its party showing Tobin at 0 Hit Points as the card does. */
fun aWalkAtTheCampWithTobinDown(): Walk = aWalkAtTheCampAfter(THE_SHORT_REST_WITH_ONE_DOWN).let { walk ->
    walk.copy(sheets = walk.sheets.map { if (it.title == "Tobin") it.down() else it })
}

/** This sheet with its first figure, its Hit Points, at 0 of its maximum. */
private fun Sheet.down(): Sheet {
    val hp = summary.first()
    val down = listOf(hp.copy(value = "0/${hp.value.substringAfter('/')}")) + summary.drop(1)
    return Sheet(actor, title, subtitle, down, tags, sections, nextFight)
}

/** A hero with no companions gone up to level 2, making the level's first pick, choosing [what]: no one done beside them. */
fun theLevelPickedAlone(what: String = "a skill"): Card = Card.of(
    "Level up!", null, null,
    listOf(Card.Member("Corin Vale", "Corin Vale reaches level 2", null, null, "Wizard · choosing $what", Icon.PointedHat, Card.Member.Step.Choosing)),
    fanfare = true,
)

/** The party gone up to level 2 with every pick made, the player's too: each of them done, no one choosing. */
fun theLevelsAllTaken(): Card = theLevelBeingPicked().let { card ->
    Card.of(card.title, card.icon, card.aside, card.members.map { it.copy(step = Card.Member.Step.Done) }, card.fanfare)
}
