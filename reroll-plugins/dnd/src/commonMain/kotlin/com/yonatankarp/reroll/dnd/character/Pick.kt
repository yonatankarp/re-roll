package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.kernel.content.ContentId

/** One thing a level's choice offers, as the answer that picks it. */
sealed interface Pick {
    val answer: CharacterBuild.Answer

    data class Subclass(val subclass: com.yonatankarp.reroll.dnd.character.Subclass) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Subclass(subclass)
    }

    /** A spell or a cantrip learned, one the rules don't cast yet among them, for the story. */
    data class LearnedSpell(val spell: ListedSpell) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Spells(listOf(spell))
    }

    data class Proficiency(val skill: Skill) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Skills(setOf(skill))
    }

    data class Expertise(val skill: Skill) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Expertise(setOf(skill))
    }

    /** A weapon, by its content, whose mastery property the character can then use. */
    data class Mastery(val weapon: ContentId) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.WeaponMastery(setOf(weapon))
    }

    data class FightingStyle(val feat: Feat) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Feats(listOf(feat))
    }

    /** A general feat, as the Ability Score Improvement feature gives. */
    data class GeneralFeat(val feat: Feat) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Feats(listOf(feat))
    }

    /** +1 to [ability], up to 20, one of a feat's Ability Score Increase. */
    data class Increase(val ability: Ability) : Pick {
        override val answer: CharacterBuild.Answer
            get() = CharacterBuild.Answer.Abilities(mapOf(ability to 1), CharacterBuild.Answer.Abilities.Cap.Twenty)
    }

    data class Variant(val variant: Feature.Variant) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Variant(variant)
    }

    data class Invocation(val invocation: com.yonatankarp.reroll.dnd.character.Invocation) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Invocation(invocation)
    }
}
