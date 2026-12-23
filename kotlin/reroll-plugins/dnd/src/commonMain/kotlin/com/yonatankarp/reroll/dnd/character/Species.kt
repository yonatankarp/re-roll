package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A character's species, as far as the rules read it: its [id], the speed it walks at, in feet, its traits, and the
 * [choices] it asks as a character of it is made, in the order it asks them. Its [size], null where not given, limits
 * what pushes, shoves and grapples a character of it; its [creatureType], null where not given, is kept to be read,
 * and plays nothing yet.
 */
class Species(
    val id: ContentId,
    val speed: Int,
    traits: List<Feature> = emptyList(),
    choices: List<OriginChoice> = emptyList(),
    val size: Size? = null,
    val creatureType: Monster.CreatureType? = null,
) {
    val traits: List<Feature> = traits.toList()

    val choices: List<OriginChoice> = choices.toList()

    /** The content names each species once, so two with the same id are the same species. */
    override fun equals(other: Any?): Boolean = other is Species && other.id == id

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "Species($id)"
}
