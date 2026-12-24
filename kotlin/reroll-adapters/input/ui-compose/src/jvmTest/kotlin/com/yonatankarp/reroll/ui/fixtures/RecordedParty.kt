package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed

/** The party in the goblin ambush's first fight, as the old game showed it: Corin Vale the wizard first, then Tobin, Bram and Oren. */
val THE_PARTY_IN_A_FIGHT: List<Sheet> get() = RecordedView.of("sheet-in-a-fight").party

/**
 * The party as Corin changes gear after the fight, as the old game showed it: the shortbow can be stowed and the ring
 * attuned, and the potion not drunk, at full health.
 */
val THE_PARTY_CHANGING_GEAR: List<Sheet> get() = RecordedView.of("sheet-changing-gear").party

/** The party at the goblins' camp, as the old game showed it. */
val THE_PARTY_AT_CAMP: List<Sheet> get() = RecordedView.of("camp").party

/**
 * The party at the goblins' camp with a fear left by the story for the next fight on Corin and Tobin, and none on Bram
 * or Oren.
 */
val THE_PARTY_AFRAID_AT_CAMP: List<Sheet>
    get() = THE_PARTY_AT_CAMP.mapIndexed { place, sheet ->
        Sheet(sheet.actor, sheet.title, sheet.subtitle, sheet.summary, sheet.tags, sheet.sections, if (place < 2) listOf("frightened") else emptyList())
    }

/** The rolls of the goblin ambush from its start to the merchant, a list for each input. */
val THE_AMBUSH_ROLLS get() = RecordedView.of("rolls").rolls

/** Stowing Corin's shortbow, offered while the party changes gear. */
val STOW_THE_SHORTBOW = Option.Id("stow:srd52:item/shortbow")

/** Drinking Corin's potion, not offered at full health. */
val DRINK_THE_POTION = Option.Id("drink:srd52:item/potion-of-healing")

/** The answer [option] gives on a row of [party]'s sheets. */
fun answerOf(party: List<Sheet>, option: Option.Id): Sheet.Answer =
    party.flatMap { sheet -> sheet.sections.flatMap { section -> section.rows.mapNotNull { it.answer } } }.first { it.option == option }

/** A walk on the old road with the party changing gear beside it, stowing the shortbow leading up the hill path. */
fun aWalkChangingGear(seed: String = "1"): Walk {
    val road = THE_ROAD_STOPS.getValue("road")
    return Walk(THE_ROAD_STOPS + ("road" to road.copy(ways = road.ways + (STOW_THE_SHORTBOW to "fight"))), Seed(seed), "road", THE_PARTY_CHANGING_GEAR)
}

/**
 * The party at the goblins' camp with Corin able to cast Mage Armor between choices: its row on his sheet's Spells
 * answers Cast, offered now.
 */
val THE_PARTY_CASTING_AT_CAMP: List<Sheet>
    get() = THE_PARTY_AT_CAMP.mapIndexed { place, sheet ->
        if (place > 0) {
            sheet
        } else {
            val cast = Sheet.Answer(
                Option.Id("cast:player:srd52:spell/mage-armor"), "Cast", "Cast between choices, outside a fight, on someone it helps",
                offered = true,
            )
            val sections = sheet.sections.map { section ->
                Sheet.Section(
                    section.title, section.layout, section.mark,
                    section.rows.map { if (it.label == "Mage Armor (1)") it.copy(answer = cast) else it },
                )
            }
            Sheet(sheet.actor, sheet.title, sheet.subtitle, sheet.summary, sheet.tags, sections, sheet.nextFight)
        }
    }
