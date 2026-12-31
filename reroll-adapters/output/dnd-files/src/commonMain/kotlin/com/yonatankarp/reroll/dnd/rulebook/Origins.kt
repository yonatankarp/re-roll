package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.yaml.BackgroundEntry
import com.yonatankarp.reroll.dnd.yaml.FeatEntry
import com.yonatankarp.reroll.dnd.yaml.SpeciesEntry
import com.yonatankarp.reroll.dnd.yaml.Words
import com.yonatankarp.reroll.kernel.content.ContentId

// The key of the choice a background asks for an origin feat in place of its own.
private const val FEAT = "feat"

/**
 * The species and backgrounds the rules play, each made once, by id: a species with its traits and what it asks, a
 * background with its feat, or the choice of any origin feat with its own offered first where it allows one in place
 * of its own, what else it asks, and the tool it names, when that is one of the content's tools.
 */
internal class Origins(private val shelf: Shelf, private val feats: Feats) {
    private val madeSpecies = Made<Species>()
    private val madeBackgrounds = Made<Background>()

    /** Every species the rules play, offered or not, in the content's order. */
    val playedSpecies: List<Species> get() = shelf.species.values.mapNotNull(::made)

    /** Every background the rules play, offered or not, in the content's order. */
    val playedBackgrounds: List<Background> get() = shelf.backgrounds.values.mapNotNull(::made)

    /** The species a hero is made of: of each name, the first the rules play in the content's order. */
    val species: List<Species>
        get() = shelf.species.values.mapNotNull { entry -> made(entry)?.let { entry.name to it } }.firstOfEachName()

    /** The backgrounds a hero is made of: of each name, the first the rules play in the content's order. */
    val backgrounds: List<Background>
        get() = shelf.backgrounds.values.mapNotNull { entry -> made(entry)?.let { entry.name to it } }.firstOfEachName()

    /** The species [id], which [from] names, or null, found, when the rules do not play it. */
    fun species(id: ContentId, from: ContentId): Species? = shelf.species[id]?.let(::made) ?: shelf.notPlayed(id, from)

    /** The background [id], which [from] names, or null, found, when the rules do not play it. */
    fun background(id: ContentId, from: ContentId): Background? =
        shelf.backgrounds[id]?.let(::made) ?: shelf.notPlayed(id, from)

    private fun made(entry: SpeciesEntry): Species? = madeSpecies.of(entry.id) { speciesOf(entry) }

    private fun made(entry: BackgroundEntry): Background? = madeBackgrounds.of(entry.id) { backgroundOf(entry) }

    private fun speciesOf(entry: SpeciesEntry): Species? {
        val traits = entry.traits.map { shelf.feature(it, entry.id) ?: return null }
        val choices = originChoices(entry.questions, shelf, feats, entry.id) ?: return null
        return Species(entry.id, entry.speed, traits, choices, Words.sizeOf[entry.size], entry.creatureType)
    }

    private fun backgroundOf(entry: BackgroundEntry): Background? {
        val own = entry.feat?.let { feats.feat(it, entry.id) ?: return null }
        val asked = originChoices(entry.questions, shelf, feats, entry.id) ?: return null
        val instead = if (entry.anyOriginFeat) insteadOf(own) else null
        val tool = entry.tool?.takeIf { shelf.equipment[it]?.tool == true }
        return Background(entry.id, entry.abilities.toSet(), entry.skills.toSet(), own.takeIf { instead == null }, tool, listOfNotNull(instead) + asked)
    }

    /** The choice of an origin feat in place of [own], which it offers first; none when no feat would be offered. */
    private fun insteadOf(own: Feat?): OriginChoice? {
        val offered = (listOfNotNull(own) + feats.ofCategory(FeatEntry.Category.Origin)).distinctBy { it.id }
        return offered.takeIf { it.isNotEmpty() }?.let { OriginChoice.Feat(FEAT, it) }
    }
}
