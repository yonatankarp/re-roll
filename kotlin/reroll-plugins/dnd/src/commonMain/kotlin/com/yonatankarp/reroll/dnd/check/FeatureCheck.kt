package com.yonatankarp.reroll.dnd.check

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill

/** The check a dungeon feature asks, as a secret door's Perception, made against whatever DC the scene sets. */
sealed interface FeatureCheck {
    /** The check made against [dc]. */
    fun against(dc: Dc): DndCheck.Rolled

    /** A check with a [skill], made with the skill's ability. */
    data class WithSkill(val skill: Skill) : FeatureCheck {
        override fun against(dc: Dc): DndCheck.Rolled = DndCheck.OfSkill(skill, dc)
    }

    /** A plain check of an [ability]. */
    data class OfAbility(val ability: Ability) : FeatureCheck {
        override fun against(dc: Dc): DndCheck.Rolled = DndCheck.OfAbility(ability, dc)
    }
}
