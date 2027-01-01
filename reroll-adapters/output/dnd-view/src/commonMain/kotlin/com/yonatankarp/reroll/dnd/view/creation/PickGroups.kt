package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.spellcasting.StorySpell
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.Sheet
import com.yonatankarp.reroll.dnd.system.SheetChange
import com.yonatankarp.reroll.dnd.system.recommendedPicks
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names

/**
 * The picks on the sheet's skills and spells: for each choice the class's first level asks, then each its species and
 * origin feats ask, every option it offered as a chip, those taken marked and the recommended ones recommended. A new
 * pick drops the oldest one taken. Spells learned for the story only fold away below the rest.
 */
internal class PickGroups(private val rulebook: Rulebook, private val names: Names, words: ContentWords) {
    private val cards = PickCards(names, words)

    fun of(sheet: Sheet): List<Creation.Group> {
        val recommended = rulebook.recommendedPicks(sheet)
        val className = names.nameOf(sheet.characterClass.id.content)
        val classGroups = sheet.picks.flatMap { (slot, taken) ->
            val offered = sheet.offers[slot].orEmpty()
            val title = "$className: ${offered.firstOrNull()?.what.orEmpty()}"
            fun chip(pick: Pick): Creation.Choice {
                val option = SheetChange.ChoosePicks(slot, swapped(taken, pick)).option.id
                return cards.of(option, pick).copy(selected = pick in taken, recommended = recommended.picks[slot].orEmpty().contains(pick))
            }
            val (story, played) = offered.partition { it.storyOnly }
            folded(title, taken.size, story.map(::chip), played.map(::chip))
        }
        val originGroups = sheet.originPicks.map { (slot, taken) ->
            val offered = sheet.originOffers[slot].orEmpty()
            val choices = offered.map { pick ->
                val option = SheetChange.ChooseOriginPicks(slot, swapped(taken, pick)).option.id
                cards.of(option, pick).copy(
                    selected = pick in taken, recommended = recommended.originPicks[slot].orEmpty().contains(pick),
                )
            }
            group("${ownerOf(slot, sheet)}: ${offered.firstOrNull()?.what.orEmpty()}", taken.size, choices)
        }
        return classGroups + originGroups
    }

    /** Who asks an origin choice: the species, else the origin feat whose choice it is. */
    private fun ownerOf(slot: String, sheet: Sheet): String = sheet.originOwners[slot]?.let(names::nameOf).orEmpty()

    private fun group(title: String, count: Int, choices: List<Creation.Choice>) = Creation.Group(
        title, if (count > 1) "Choose $count. A new pick replaces the oldest." else "Choose 1.",
        Creation.Group.Layout.Chips, choices, folded = false,
    )

    /**
     * One group of the chips offered, or, when some but not all are of spells learned for the story only, those [played]
     * with the [story] ones folded below them.
     */
    private fun folded(title: String, count: Int, story: List<Creation.Choice>, played: List<Creation.Choice>): List<Creation.Group> {
        if (story.isEmpty() || played.isEmpty()) return listOf(group(title, count, played + story))
        return listOf(
            group(title, count, played),
            Creation.Group("More, for the story only", "The rules don't play these in a fight yet.", Creation.Group.Layout.Chips, story, folded = true),
        )
    }
}

/**
 * [taken] with the oldest dropped and [pick] added last. For a pick taken already this is no change the sheet offers,
 * and its chip is not pressed.
 */
private fun <P> swapped(taken: List<P>, pick: P): List<P> = taken.drop(1) + pick

/** What a choice offering this pick asks for, as "a skill". */
private val Pick.what: String
    get() = when (this) {
        is Pick.LearnedSpell -> if (spell.level.isCantrip) "a cantrip" else "a spell"
        is Pick.Proficiency, is Pick.Expertise -> "a skill"
        is Pick.FightingStyle, is Pick.GeneralFeat -> "a feat"
        is Pick.Increase -> "an ability to increase by 1"
        is Pick.Subclass -> "a subclass"
        is Pick.Mastery -> "a weapon to master"
        is Pick.Invocation, is Pick.Variant -> "an option"
    }

private val OriginPick.what: String
    get() = when (this) {
        is OriginPick.Proficiency -> "a skill"
        is OriginPick.Lineage -> "an option"
        is OriginPick.OriginFeat -> "a feat"
        is OriginPick.SpellAbility -> "your spellcasting ability for its spells"
    }

/** The origin feat this pick takes; none for any other pick. */
private val OriginPick.feat
    get() = when (this) {
        is OriginPick.OriginFeat -> feat
        is OriginPick.Proficiency, is OriginPick.Lineage, is OriginPick.SpellAbility -> null
    }

/** Whether this pick is a spell learned for the story only, which the rules don't play in a fight yet. */
private val Pick.storyOnly: Boolean
    get() = this is Pick.LearnedSpell && spell is StorySpell
