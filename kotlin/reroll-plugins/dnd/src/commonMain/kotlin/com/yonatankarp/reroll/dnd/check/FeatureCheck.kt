package com.yonatankarp.reroll.dnd.check

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The check a dungeon feature asks, as a secret door's Perception, made against whatever DC the scene sets, and the
 * [tool] it is made with, if it needs one, as Thieves' Tools to pick a lock.
 */
sealed interface FeatureCheck {
    val tool: ContentId?

    /** The check made against [dc]. */
    fun against(dc: Dc): DndCheck.Rolled

    /** A check with a [skill], made with the skill's ability. */
    data class WithSkill(val skill: Skill, override val tool: ContentId? = null) : FeatureCheck {
        override fun against(dc: Dc): DndCheck.Rolled = DndCheck.OfSkill(skill, dc)
    }

    /** A plain check of an [ability]. */
    data class OfAbility(val ability: Ability, override val tool: ContentId? = null) : FeatureCheck {
        override fun against(dc: Dc): DndCheck.Rolled = DndCheck.OfAbility(ability, dc)
    }
}
