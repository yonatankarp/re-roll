package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.spellcasting.Spell

/** One thing a level's choice offers, as the answer that picks it. */
sealed interface Pick {
    val answer: CharacterBuild.Answer

    data class Subclass(val subclass: com.yonatankarp.reroll.dnd.character.Subclass) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Subclass(subclass)
    }

    data class LearnedSpell(val spell: Spell) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Spells(listOf(spell))
    }

    data class Expertise(val skill: Skill) : Pick {
        override val answer: CharacterBuild.Answer get() = CharacterBuild.Answer.Expertise(setOf(skill))
    }
}
