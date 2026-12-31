package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.yaml.FeatEntry
import com.yonatankarp.reroll.kernel.content.ContentId

// The feat whose extra attack with a Light weapon keeps the ability modifier: it grants no feature, and the rules read
// it by its name.
private const val TWO_WEAPON_FIGHTING = "two-weapon-fighting"

// The feat that raises one ability by 2 or two by 1, read by its name as no other key says so: two increases of any
// ability, taken again at every level that gives a feat.
// shortcut: only this feat is repeatable, so a book's other repeatable general feat is taken once; upgrade with a
// repeatable key in the feat format.
private const val ABILITY_SCORE_IMPROVEMENT = "ability-score-improvement"

/**
 * The feats the rules play, each made once, by id: a feat grants at most one feature, and one granting several is not
 * played yet.
 */
internal class Feats(private val shelf: Shelf) {
    private val made = Made<Feat>()

    /** The feat [id], which [from] names, or null, found, when the rules do not play it. */
    fun feat(id: ContentId, from: ContentId): Feat? {
        val entry = shelf.feats[id] ?: return shelf.notPlayed(id, from)
        return made.of(id) { featOf(entry) } ?: shelf.notPlayed(id, from)
    }

    /**
     * The feats of [category] the rules play, in the content's order, but a feat printed once and kept as one version
     * per spell list, as Magic Initiate, which is offered by its versions.
     */
    fun ofCategory(category: FeatEntry.Category): List<Feat> =
        shelf.feats.values.filter { it.category == category && !versioned(it) }
            .mapNotNull { entry -> made.of(entry.id) { featOf(entry) } }

    private fun versioned(feat: FeatEntry): Boolean = shelf.feats.values.any { other ->
        other.id.toString().startsWith("${feat.id}-") && other.name.startsWith("${feat.name} (")
    }

    private fun featOf(entry: FeatEntry): Feat? {
        val grant = when (entry.grants.size) {
            0 -> twoWeaponFighting(entry)
            1 -> shelf.feature(entry.grants.single(), entry.id) ?: return null
            else -> return null
        }
        val choices = originChoices(entry.questions, shelf, this, entry.id) ?: return null
        val improves = entry.id.name == ABILITY_SCORE_IMPROVEMENT
        return Feat(
            Feat.Id(entry.id), grant, choices, entry.teachesSpells,
            if (improves) Ability.entries.toSet() else entry.abilityIncrease, entry.requires, entry.prerequisite,
            increases = if (improves) 2 else 1, repeatable = improves,
        )
    }

    // Two-Weapon Fighting's own feature, which the rules play from the feat's name.
    private fun twoWeaponFighting(entry: FeatEntry): Feature? = entry.takeIf { it.id.name == TWO_WEAPON_FIGHTING }?.let {
        Feature(Feature.Id(ContentId(it.id.plugin, "feature", it.id.name)), it.name, listOf(Passive.TwoWeaponFighting), null, emptyList())
    }
}
