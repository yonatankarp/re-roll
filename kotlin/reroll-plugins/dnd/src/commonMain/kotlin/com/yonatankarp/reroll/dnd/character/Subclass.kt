package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A class's subclass, as far as the rules read it: its [name] and the features it grants at levels of its class, in
 * the order listed. Its [id] names it: two with the same id are the same subclass. Whether it is printed for the 2014
 * rules ([edition2014]) is kept to be read, and plays nothing yet.
 */
class Subclass(val id: Id, val name: String, grants: Map<Level, List<Feature>>, val edition2014: Boolean = false) {
    private val grants: Map<Level, List<Feature>> = grants.mapValues { (_, features) -> features.toList() }

    /** The features granted at [level] of the class and below, in the order the subclass lists them. */
    fun featuresTo(level: Level): List<Feature> = grants.filterKeys { it.value <= level.value }.values.flatten()

    init {
        require(name.isNotBlank()) { "Subclass $id needs a name" }
    }

    override fun equals(other: Any?): Boolean = other is Subclass && other.id == id

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "Subclass($id)"

    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }
}
