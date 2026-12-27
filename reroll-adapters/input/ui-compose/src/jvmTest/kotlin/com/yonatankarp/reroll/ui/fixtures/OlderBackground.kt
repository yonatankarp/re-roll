package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option

// An older book's background on the sheet, which no shipped content has, so no recording reached it: the steps built
// by hand from the recorded ones of the goblin ambush's wizard, each group as D&D draws it for a background whose
// increase goes to any ability and which asks for an origin feat, here the wanderer.

/** The wanderer's card among the backgrounds, as D&D draws a background whose increase goes to any ability. */
private val WANDERER_CARD = Creation.Choice(
    Option.Id("background:a:background/wanderer"), "Wanderer", "Any abilities · an Origin feat",
    "Abilities: any\n\nSkills: Survival\n\nFeat: an Origin feat of your choice", selected = false, recommended = false,
)

/** The background step with the wanderer's card last among the recorded ones. */
fun theWandererOnOffer(): Creation = with(RecordedView.of("creation-background").creation) {
    val cards = groups.map { Creation.Group(it.title, it.note, it.layout, it.choices + WANDERER_CARD, it.folded) }
    Creation(steps, heading, intro, choices, summary, doors, cards, steppers, hero, review, next)
}

/** The hero card of the recorded wizard, its background the wanderer in place of the recorded one. */
private fun Creation.Hero?.ofTheWanderer(): Creation.Hero? = this?.let {
    Creation.Hero(it.title, it.subtitle.substringBeforeLast(" · ") + " · Wanderer", it.numbers, it.abilities, it.strengths, it.picture)
}

private fun chip(option: String, label: String, selected: Boolean = false, recommended: Boolean = false) =
    Creation.Choice(Option.Id(option), label, null, null, selected = selected, recommended = recommended)

private val ABILITIES = listOf("str", "dex", "con", "int", "wis", "cha")

/**
 * The abilities step of a wizard of the wanderer, its increase by its shape, +2 and +1, then by the ability each goes
 * to: the +2 on Intelligence and the +1 on Constitution, as D&D recommends a wizard's.
 */
fun theWanderersRaises(): Creation = with(RecordedView.of("creation-abilities").creation) {
    fun twoTo(ability: String) = when (ability) {
        "int" -> "increase:int:2,con:1"
        "con" -> "increase:con:2,int:1"
        else -> "increase:$ability:2,con:1"
    }
    fun oneTo(ability: String) = when (ability) {
        "con" -> "increase:int:2,con:1"
        "int" -> "increase:con:2,int:1"
        else -> "increase:int:2,$ability:1"
    }
    val raises = listOf(
        Creation.Group(
            "Wanderer raises", null, Creation.Group.Layout.Segmented,
            listOf(
                chip("increase:int:2,con:1", "+2 and +1", selected = true, recommended = true),
                chip("increase:con:1,dex:1,int:1", "+1 to three"),
            ),
            folded = false,
        ),
        Creation.Group(
            "+2 to", "Choose 1.", Creation.Group.Layout.Chips,
            ABILITIES.map { chip(twoTo(it), it.uppercase(), selected = it == "int", recommended = it == "int") }, folded = false,
        ),
        Creation.Group(
            "+1 to", "Choose 1.", Creation.Group.Layout.Chips,
            ABILITIES.map { chip(oneTo(it), it.uppercase(), selected = it == "con", recommended = it == "con") }, folded = false,
        ),
    )
    Creation(steps, heading, intro, choices, summary, doors, groups.take(1) + raises, steppers, hero.ofTheWanderer(), review, next)
}

/** The skills and spells step with the origin feat the wanderer asks last, Alert taken as D&D recommends. */
fun theWanderersFeat(): Creation = with(RecordedView.of("creation-skills").creation) {
    val feats = listOf("alert" to "Alert", "savage-attacker" to "Savage Attacker", "skilled" to "Skilled").map { (id, name) ->
        chip("pick:wanderer-feat=srd52:feat/$id", name, selected = id == "alert", recommended = id == "alert")
    }
    val feat = Creation.Group("Wanderer: a feat", "Choose 1.", Creation.Group.Layout.Chips, feats, folded = false)
    Creation(steps, heading, intro, choices, summary, doors, groups + feat, steppers, hero.ofTheWanderer(), review, next)
}
