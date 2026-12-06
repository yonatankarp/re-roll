package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.Feature

/** A character's species, as far as the rules read it: the speed it walks at, in feet, and its traits. */
class Species(val speed: Int, traits: List<Feature> = emptyList()) {
    val traits: List<Feature> = traits.toList()
}
