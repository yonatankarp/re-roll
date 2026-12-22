package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.yaml.BackgroundEntry
import com.yonatankarp.reroll.dnd.yaml.SpeciesEntry
import com.yonatankarp.reroll.dnd.yaml.Words
import com.yonatankarp.reroll.kernel.content.ContentId

// A background's increase goes to three abilities; one that names any is not played yet.
private const val INCREASED = 3

/**
 * The species and backgrounds the rules play, each made once, by id: a species with its traits and what it asks, a
 * background with its feat and the tool it names, found among the content's tools by name.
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
        if (entry.abilities.size != INCREASED) return null
        val feat = entry.feat?.let { feats.feat(it, entry.id) ?: return null }
        return Background(entry.id, entry.abilities.toSet(), entry.skills.toSet(), feat, entry.tool?.let(::toolNamed))
    }

    // The first tool by the content's order whose name is [name], in any case, with no apostrophe, and with no words
    // in brackets after it, as "Gaming Set" names "Gaming Set (Dice)".
    private fun toolNamed(name: String): ContentId? =
        shelf.equipment.values.firstOrNull { it.tool && keyOf(it.item.name) == keyOf(name) }?.id

    private fun keyOf(name: String): String = name.lowercase().replace(QUOTES, "").replace(BRACKETED, "").trim()
}

private val QUOTES = Regex("[’']")
private val BRACKETED = Regex("""\s*\(.*\)\s*$""")
