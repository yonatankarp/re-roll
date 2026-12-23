package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A character's species, as far as the rules read it: its [id], the speed it walks at, in feet, its traits, the
 * [choices] it asks as a character of it is made, in the order it asks them, and the [creatureType] its characters are.
 * Its [size], null where not given, limits what pushes, shoves and grapples a character of it.
 */
class Species(
    val id: ContentId,
    val speed: Int,
    traits: List<Feature> = emptyList(),
    choices: List<OriginChoice> = emptyList(),
    val size: Size? = null,
    val creatureType: CreatureType = CreatureType.Humanoid,
) {
    val traits: List<Feature> = traits.toList()

    val choices: List<OriginChoice> = choices.toList()

    /** The content names each species once, so two with the same id are the same species. */
    override fun equals(other: Any?): Boolean = other is Species && other.id == id

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "Species($id)"
}
