package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature

/** One thing an origin choice offers, as the answer that picks it. */
sealed interface OriginPick {
    val answer: CharacterBuild.Answer

    data class Proficiency(val skill: Skill) : OriginPick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Skills(setOf(skill))
    }

    /** One of a species' lineages, or another of its traits' options, as a dragonborn's ancestry. */
    data class Lineage(val lineage: Feature) : OriginPick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Lineage(lineage)
    }

    /** An origin feat, as the human's Versatile gives. */
    data class OriginFeat(val feat: Feat) : OriginPick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Feats(listOf(feat))
    }

    /** The ability the spells of the species' traits are cast with. */
    data class SpellAbility(val ability: Ability) : OriginPick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.SpellAbility(ability)
    }
}
