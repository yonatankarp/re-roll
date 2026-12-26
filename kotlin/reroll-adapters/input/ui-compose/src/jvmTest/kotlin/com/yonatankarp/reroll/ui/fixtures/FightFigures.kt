package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Figures
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Odds

/**
 * The recorded turn's [groups] as a rule system that works out its fight rows' figures would give them, until the
 * recordings carry them: each attack and spell with its name, reach, odds and effect, as #416's table of cases has them,
 * its small print cut to what sits behind the tap (the content's words after the numbers sentence), the level 1 spells
 * noted [SLOTS_LEFT]; the tactics, items and the rest as recorded.
 */
fun withFigures(groups: List<ChoiceGroup>): List<ChoiceGroup> = groups.map { group ->
    ChoiceGroup(group.title, group.choices.map(::figured), SLOTS_LEFT.takeIf { group.title == "Level 1 spells" })
}

private fun figured(choice: ChoiceGroup.Choice): ChoiceGroup.Choice {
    if (choice.option.value.substringBefore(':') !in FOUGHT) return choice
    val slug = choice.option.value.substringAfterLast('/').substringBefore('|')
    val name = choice.label.substringBefore(':')
    val figures = when (slug) {
        "dagger" -> Figures(name, "20/60 ft", Odds.Bonus(4), "1d4+2 piercing")
        "shortbow" -> Figures(name, "80/320 ft", Odds.Bonus(4), "1d6+2 piercing")
        "fire-bolt" -> Figures(name, "120 ft", Odds.Bonus(5), "1d10 fire")
        "ray-of-frost" -> Figures(name, "60 ft", Odds.Bonus(5), "1d8 cold")
        "light" -> Figures(name, "Touch")
        "magic-missile" -> Figures(name, "120 ft", null, "3 × 1d4+1 force")
        "sleep" -> Figures(name, "60 ft, 5-ft sphere", Odds.Save(13, "Wis"), "Incapacitated")
        "mage-armor" -> Figures(name, "Touch")
        else -> return choice
    }
    return choice.copy(detail = choice.detail?.substringAfter("\n\n", "")?.takeIf { it.isNotEmpty() }, figures = figures)
}

/** The kinds of option a fight row figures: an attack, a throw and a spell; a tactic, an item or a move has none. */
private val FOUGHT = setOf("weapon", "throw", "spell")

/** The note the level 1 spells' group carries: the slots left. */
const val SLOTS_LEFT = "2 slots"
