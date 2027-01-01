package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A feat a character takes, named by its [id], the feature it grants, if any, the [choices] it asks when taken as a
 * character is made, as Skilled's three skills, and whether it [teachesSpells], as Magic Initiate does. What a
 * character needs to take it: its [prerequisite], and what it [requires], met by any one of them (a species, a feature,
 * a trait or lineage among them, or a feat taken). Taken as a level's feat, its Ability Score Increase raises one of
 * [abilityIncrease] by 1, [increases] times, the same one again or another, as the Ability Score Improvement feat's
 * twice; and only a [repeatable] feat is taken more than once.
 */
class Feat(
    val id: Id,
    val grant: Feature?,
    choices: List<OriginChoice> = emptyList(),
    val teachesSpells: Boolean = false,
    abilityIncrease: Set<Ability> = emptySet(),
    requires: List<ContentId> = emptyList(),
    val prerequisite: Prerequisite = Prerequisite.NONE,
    val increases: Int = 1,
    val repeatable: Boolean = false,
) {
    init {
        require(increases >= 1) { "A feat's increase raises at least once, not $increases" }
    }

    val choices: List<OriginChoice> = choices.toList()

    val abilityIncrease: Set<Ability> = abilityIncrease.toSet()

    val requires: List<ContentId> = requires.toList()

    /** The content names each feat once, so two with the same id are the same feat. */
    override fun equals(other: Any?): Boolean = other is Feat && other.id == id

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "Feat($id)"

    /**
     * The prerequisite a feat prints, which a character must meet to take it: one whose every part the rules check
     * ([Checked]), or one with a part they can't check yet ([Unchecked]), which no character meets.
     */
    sealed interface Prerequisite {
        /**
         * Whether a character of [level], its character level, with [abilities] as they stand, and which can cast spells
         * through Spellcasting or Pact Magic ([casts]) or not, meets it.
         */
        fun metBy(level: Level, abilities: AbilityScores, casts: Boolean): Boolean

        /**
         * A prerequisite the rules check: at least [level], a [score] of at least so much in one of some abilities,
         * and the Spellcasting or Pact Magic feature where it asks for [spellcasting]; each only where written.
         */
        class Checked(private val level: Level?, private val score: Minimum?, private val spellcasting: Boolean) : Prerequisite {
            override fun metBy(level: Level, abilities: AbilityScores, casts: Boolean): Boolean =
                (this.level == null || this.level.value <= level.value) && (score == null || score.metBy(abilities)) &&
                    (!spellcasting || casts)
        }

        /** A prerequisite with a part the rules can't check yet, as a campaign's: never met, so the feat is never offered. */
        data object Unchecked : Prerequisite {
            override fun metBy(level: Level, abilities: AbilityScores, casts: Boolean): Boolean = false
        }

        /** A score of at least [least] in any one of [abilities], as Grappler's Strength or Dexterity 13. */
        class Minimum(abilities: Set<Ability>, private val least: Ability.Score) {
            private val abilities: Set<Ability> = abilities.toSet()

            init {
                require(this.abilities.isNotEmpty()) { "A minimum score names at least one ability" }
            }

            /** Whether any one of its abilities is at least its least among [scores]. */
            fun metBy(scores: AbilityScores): Boolean = abilities.any { scores[it].value >= least.value }
        }

        companion object {
            /** Nothing needed. */
            val NONE: Prerequisite = Checked(null, null, false)
        }
    }

    @JvmInline
    value class Id(private val id: ContentId) {
        /** The content entry it names. */
        val content: ContentId get() = id

        /** Its name within its plugin's content, the same in every book that prints it. */
        internal val name: String get() = id.name

        override fun toString(): String = id.toString()
    }
}
