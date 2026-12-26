package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A ready-made character as its file holds it: what the choice calls it, the [hero] it is played as, if it names one,
 * its build, with its species, background, classes and what it picked by id, and the equipment it starts with, by id,
 * in the order written.
 */
class PregenEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val name: String,
    val hero: String?,
    val base: AbilityScores,
    val species: ContentId,
    val background: ContentId,
    backgroundIncrease: Map<Ability, Int>,
    levels: List<Level>,
    equipment: List<ContentId>,
) : DndEntry {
    /** What its background added to each ability. */
    val backgroundIncrease: Map<Ability, Int> = backgroundIncrease.toMap()

    /** Each level taken, in the order taken. */
    val levels: List<Level> = levels.toList()

    val equipment: List<ContentId> = equipment.toList()

    override val references: List<ContentId>
        get() = listOf(species, background) + levels.flatMap { it.references } + equipment

    /**
     * One level taken in a class, by id: the Hit Points the file says it gained, which the rules work out for
     * themselves, and what was picked at it, in the order written.
     */
    class Level(val characterClass: ContentId, val hitPointGain: Int, answers: List<Answer>, named: List<ContentId>) {
        val answers: List<Answer> = answers.toList()

        /** The ids every one of its picks names, one the rules do not play yet among them, held to the run all the same. */
        val named: List<ContentId> = named.toList()

        val references: List<ContentId> get() = (listOf(characterClass) + answers.flatMap { it.references } + named).distinct()
    }

    /** What was picked at a level, naming the content picked by id. */
    sealed interface Answer {
        val references: List<ContentId>

        /** Skills to be proficient in. */
        class Skills(skills: Set<Skill>) : Answer {
            val skills: Set<Skill> = skills.toSet()

            override val references: List<ContentId> get() = emptyList()
        }

        /** Skills to be proficient in with expertise. */
        class Expertise(skills: Set<Skill>) : Answer {
            val skills: Set<Skill> = skills.toSet()

            override val references: List<ContentId> get() = emptyList()
        }

        /** Spells learned or prepared. */
        class Spells(spells: List<ContentId>) : Answer {
            val spells: List<ContentId> = spells.toList()

            override val references: List<ContentId> get() = spells
        }

        /** Feats taken. */
        class Feats(feats: List<ContentId>) : Answer {
            val feats: List<ContentId> = feats.toList()

            override val references: List<ContentId> get() = feats
        }

        /** Weapons whose mastery property the character can use. */
        class WeaponMastery(weapons: Set<ContentId>) : Answer {
            val weapons: Set<ContentId> = weapons.toSet()

            override val references: List<ContentId> get() = weapons.toList()
        }

        /** The variant picked, by its id, of a feature that has them. */
        class Variant(val feature: ContentId, val variant: String) : Answer {
            override val references: List<ContentId> get() = listOf(feature)
        }
    }
}
