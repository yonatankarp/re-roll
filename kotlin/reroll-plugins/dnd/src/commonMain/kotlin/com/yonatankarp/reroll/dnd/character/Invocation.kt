package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.StorySpell

/**
 * An Eldritch Invocation a Warlock may take: the [feature] it gives, what a character needs to take it, whether its
 * content only [tells] what it does, and what taking it [asks] besides, as Pact of the Tome's cantrips and rituals.
 * Two invocations of the same feature are the same invocation.
 */
class Invocation(val feature: Feature, val prerequisite: Prerequisite, val tells: Boolean, asks: List<CharacterClass.Choice>) {
    val asks: List<CharacterClass.Choice> = asks.toList()

    /**
     * Whether taking it does anything the rules play: its feature does something all the time or can be used, or it
     * asks picks of its own; one that does nothing is taken for the story only.
     */
    val plays: Boolean get() = feature.passives.isNotEmpty() || feature.activations.isNotEmpty() || asks.isNotEmpty()

    override fun equals(other: Any?): Boolean = other is Invocation && other.feature.id == feature.id

    override fun hashCode(): Int = feature.id.hashCode()

    override fun toString(): String = "Invocation(${feature.id})"

    /**
     * What a character needs to take an invocation: at least [level] in the class, every feature of [features], and a
     * known [cantrip] of a kind, where any is written.
     */
    class Prerequisite(val level: Level?, features: Set<Feature.Id>, val cantrip: Cantrip?) {
        val features: Set<Feature.Id> = features.toSet()

        /**
         * Whether a character at [classLevel] of the class, with [had] features and knowing [known] spells of the class,
         * those learned at its levels, meets it.
         */
        fun metBy(classLevel: Level, had: Set<Feature.Id>, known: List<ListedSpell>): Boolean =
            (level == null || level.value <= classLevel.value) && had.containsAll(features) &&
                (cantrip == null || known.any { it.level.isCantrip && cantrip.isMetBy(it) })

        /** The kind of cantrip an invocation needs known: one that deals damage, or one that deals it with an attack roll. */
        enum class Cantrip {
            Damage,
            Attack,
            ;

            /** Whether [spell] is such a cantrip; one the rules don't cast yet never is, as what it does isn't known. */
            fun isMetBy(spell: ListedSpell): Boolean = when (spell) {
                is StorySpell -> false
                is Spell -> when (val resolves = spell.resolves) {
                    is Spell.Resolution.Attack -> true
                    is Spell.Resolution.Save -> this == Damage && resolves.onFail is Spell.Resolution.Save.OnFail.Damages
                    is Spell.Resolution.Automatic.Darts -> this == Damage
                    is Spell.Resolution.Automatic.Gives -> false
                }
            }
        }

        companion object {
            /** Nothing needed. */
            val NONE: Prerequisite = Prerequisite(null, emptySet(), null)
        }
    }
}
