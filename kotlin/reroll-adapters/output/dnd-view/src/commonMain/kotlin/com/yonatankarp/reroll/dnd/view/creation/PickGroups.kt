package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.Sheet
import com.yonatankarp.reroll.dnd.system.SheetChange
import com.yonatankarp.reroll.dnd.system.recommendedPicks
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names

/**
 * The picks on the sheet's skills and spells: for each choice the class's first level asks, then each its species and
 * origin feats ask, every option it offered as a chip, those taken marked and the recommended ones recommended. A new
 * pick takes the place of the first one taken. Spells learned for the story only fold away below the rest.
 */
internal class PickGroups(private val rulebook: Rulebook, private val names: Names, words: ContentWords) {
    private val cards = PickCards(names, words)

    fun of(sheet: Sheet): List<Creation.Group> {
        val recommended = rulebook.recommendedPicks(sheet)
        val className = names.nameOf(sheet.characterClass.id.content)
        val classGroups = sheet.picks.flatMap { (slot, taken) ->
            val offered = sheet.offers[slot].orEmpty()
            val choices = offered.map { pick ->
                val option = SheetChange.ChoosePicks(slot, swapped(taken, pick)).option.id
                cards.of(option, pick).copy(selected = pick in taken, recommended = recommended.picks[slot].orEmpty().contains(pick))
            }
            folded(group("$className: ${offered.firstOrNull()?.what.orEmpty()}", taken.size, choices))
        }
        val originGroups = sheet.originPicks.flatMap { (slot, taken) ->
            val offered = sheet.originOffers[slot].orEmpty()
            val choices = offered.map { pick ->
                val option = SheetChange.ChooseOriginPicks(slot, swapped(taken, pick)).option.id
                cards.of(option, pick).copy(
                    selected = pick in taken, recommended = recommended.originPicks[slot].orEmpty().contains(pick),
                )
            }
            folded(group("${ownerOf(slot, sheet)}: ${offered.firstOrNull()?.what.orEmpty()}", taken.size, choices))
        }
        return classGroups + originGroups
    }

    /** Who asks an origin choice, by the name its key starts with: the species, else the origin feat whose choice it is. */
    private fun ownerOf(slot: String, sheet: Sheet): String {
        if (slot.startsWith("${sheet.species.id.name}-")) return names.nameOf(sheet.species.id)
        val feats = listOfNotNull(sheet.background.feat) + sheet.originPicks.values.flatten().mapNotNull { it.feat }
        return feats.firstOrNull { slot.startsWith("${it.id.content.name}-") }?.let { names.nameOf(it.id.content) }.orEmpty()
    }

    private fun group(title: String, count: Int, choices: List<Creation.Choice>) = Creation.Group(
        title, if (count > 1) "Choose $count. A new pick replaces the oldest." else "Choose 1.",
        Creation.Group.Layout.Chips, choices, folded = false,
    )

    /** [group] with the spells learned for the story only folded below it, when some but not all of it are. */
    private fun folded(group: Creation.Group): List<Creation.Group> {
        val (story, played) = group.choices.partition { it.label.endsWith(STORY_ONLY) }
        if (story.isEmpty() || played.isEmpty()) return listOf(group)
        return listOf(
            Creation.Group(group.title, group.note, group.layout, played, folded = false),
            Creation.Group("More, for the story only", "The rules don't play these in a fight yet.", group.layout, story, folded = true),
        )
    }

    private companion object {
        const val STORY_ONLY = " (story only)"
    }
}

/** [taken] with [pick] in place of the first taken; as it is when [pick] is taken already. */
private fun <P> swapped(taken: List<P>, pick: P): List<P> =
    if (pick in taken || taken.isEmpty()) taken else listOf(pick) + taken.drop(1)

/** What a choice offering this pick asks for, as "a skill". */
private val Pick.what: String
    get() = when (this) {
        is Pick.LearnedSpell -> if (spell.level.isCantrip) "a cantrip" else "a spell"
        is Pick.Proficiency, is Pick.Expertise -> "a skill"
        is Pick.FightingStyle -> "a feat"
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
