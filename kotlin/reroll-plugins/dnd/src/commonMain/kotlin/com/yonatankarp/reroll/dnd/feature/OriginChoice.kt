package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill

/**
 * A question a character's species or an origin feat asks as the character is made, at its first level only, after
 * those its class asks there, answered [count] picks one at a time.
 */
sealed interface OriginChoice {
    /** The name the content gives it, which a choice another species asks may share, as the ability spells are cast with. */
    val id: String

    val count: Int

    /** Skills to be proficient in among [from], as the human's Skillful or the Skilled feat. */
    class Skills(override val id: String, override val count: Int, from: List<Skill>) : OriginChoice {
        val from: List<Skill> = from.toList()

        init {
            require(count >= 1) { "A choice asks at least one pick, not $count" }
        }
    }

    /** One of the [lineages], each a feature, as an elf's Elven Lineage or a dragonborn's Draconic Ancestry. */
    class Lineage(override val id: String, lineages: List<Feature>) : OriginChoice {
        val lineages: List<Feature> = lineages.toList()

        override val count: Int get() = 1

        init {
            require(lineages.isNotEmpty()) { "A lineage is chosen among at least one" }
        }
    }

    /** One of the origin [feats], as the human's Versatile. */
    class Feat(override val id: String, feats: List<com.yonatankarp.reroll.dnd.feature.Feat>) : OriginChoice {
        val feats: List<com.yonatankarp.reroll.dnd.feature.Feat> = feats.toList()

        override val count: Int get() = 1

        init {
            require(feats.isNotEmpty()) { "A feat is chosen among at least one" }
        }
    }

    /** The ability the spells of its traits are cast with, one of [from], as an elf's, a gnome's or a tiefling's. */
    class SpellAbility(override val id: String, from: List<Ability>) : OriginChoice {
        val from: List<Ability> = from.toList()

        override val count: Int get() = 1

        init {
            require(from.isNotEmpty()) { "A spellcasting ability is chosen among at least one" }
        }
    }
}
