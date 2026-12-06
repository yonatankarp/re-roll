package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.progression.Level

/** A class's subclass, as far as the rules read it: the features it grants at levels of its class, in the order listed. */
class Subclass(grants: Map<Level, List<Feature>>) {
    private val grants: Map<Level, List<Feature>> = grants.mapValues { (_, features) -> features.toList() }

    /** The features granted at [level] of the class and below, in the order the subclass lists them. */
    fun featuresTo(level: Level): List<Feature> = grants.filterKeys { it.value <= level.value }.values.flatten()
}
