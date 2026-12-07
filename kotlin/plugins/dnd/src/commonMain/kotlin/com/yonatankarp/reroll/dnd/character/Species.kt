package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A character's species, as far as the rules read it: its [id], the speed it walks at, in feet, its traits, and the
 * [choices] it asks as a character of it is made, in the order it asks them.
 */
class Species(
    val id: ContentId,
    val speed: Int,
    traits: List<Feature> = emptyList(),
    choices: List<OriginChoice> = emptyList(),
) {
    val traits: List<Feature> = traits.toList()

    val choices: List<OriginChoice> = choices.toList()
}
