package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A feat a character takes, named by its [id], the feature it grants, if any, the [choices] it asks when taken as a
 * character is made, as Skilled's three skills, and whether it [teachesSpells], as Magic Initiate does. Its Ability
 * Score Increase, +1 to one of [abilityIncrease], and what it [requires], met by any one of them (a species, a trait or
 * lineage, or a feat taken), are kept to be read, and play nothing yet.
 */
class Feat(
    val id: Id,
    val grant: Feature?,
    choices: List<OriginChoice> = emptyList(),
    val teachesSpells: Boolean = false,
    abilityIncrease: Set<Ability> = emptySet(),
    requires: List<ContentId> = emptyList(),
) {
    val choices: List<OriginChoice> = choices.toList()

    val abilityIncrease: Set<Ability> = abilityIncrease.toSet()

    val requires: List<ContentId> = requires.toList()

    /** The content names each feat once, so two with the same id are the same feat. */
    override fun equals(other: Any?): Boolean = other is Feat && other.id == id

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "Feat($id)"

    @JvmInline
    value class Id(private val id: ContentId) {
        /** The content entry it names. */
        val content: ContentId get() = id

        /** Its name within its plugin's content, the same in every book that prints it. */
        internal val name: String get() = id.name

        override fun toString(): String = id.toString()
    }
}
