package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option

// How the sheet names an origin pick and the choice it answers.

/** A skill by its name, a lineage and a feat by their id and name, a spellcasting ability by its first three letters. */
internal val OriginPick.option: Option
    get() = when (this) {
        is OriginPick.Proficiency -> Option(Option.Id(skill.name.replaceFirstChar { it.lowercase() }), skill.name)
        is OriginPick.Lineage -> Option(Option.Id(lineage.id.toString()), lineage.name)
        is OriginPick.OriginFeat -> Option(Option.Id(feat.id.toString()), feat.grant?.name ?: feat.id.toString())
        is OriginPick.SpellAbility -> Option(Option.Id(ability.code), ability.name)
    }

/**
 * The key of [choice], asked of a character of [species] and [background] taking [feats]: the name of its owner, the
 * species, the background or the feat whose choices hold it, and what it asks. Each species, background and feat asks
 * at most one choice of each kind.
 */
internal fun originKey(choice: OriginChoice, species: Species, background: Background, feats: List<Feat>): String =
    "${originOwner(choice, species, background, feats).name}-${choice.kind}"

/**
 * Who asks [choice] of a character of [species] and [background] taking [feats]: the species, the background, or the
 * feat whose choices hold it.
 */
internal fun originOwner(choice: OriginChoice, species: Species, background: Background, feats: List<Feat>): ContentId {
    if (choice in species.choices) return species.id
    if (choice in background.choices) return background.id
    return checkNotNull(feats.firstOrNull { choice in it.choices }) { "No species, background or feat asks $choice" }.id.content
}

/**
 * [picks] with those taken for a choice [before] asks moved to the key of the choice [after] asks under the same id,
 * as the ability an elf's or a gnome's spells are cast with, so a new species keeps them while it offers them. A
 * choice of the same kind under another id, as an elf's Keen Senses and a human's Skillful, keeps nothing.
 */
internal fun carried(picks: Map<String, List<OriginPick>>, before: Species, after: Species): Map<String, List<OriginPick>> {
    val moved = before.choices.mapNotNull { asked ->
        after.choices.firstOrNull { it.id == asked.id }?.let { speciesKey(asked, before) to speciesKey(it, after) }
    }.toMap()
    return picks.mapKeys { (slot, _) -> moved[slot] ?: slot }
}

private fun speciesKey(choice: OriginChoice, species: Species) = "${species.id.name}-${choice.kind}"

private val OriginChoice.kind: String
    get() = when (this) {
        is OriginChoice.Skills -> "skills"
        is OriginChoice.Lineage -> "lineage"
        is OriginChoice.Feat -> "feat"
        is OriginChoice.SpellAbility -> "spellcasting"
    }
