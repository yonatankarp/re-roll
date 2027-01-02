package com.yonatankarp.reroll.dnd.check

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentId

/** A check a scene asks of the player's character, against a [dc]. */
sealed interface DndCheck : Check {
    val dc: Dc

    /** A check that says itself what is rolled: a skill, or an ability alone. */
    sealed interface Rolled : DndCheck {
        override val references: List<ContentId> get() = emptyList()
    }

    /** A check with a [skill], made with the skill's ability. */
    data class OfSkill(val skill: Skill, override val dc: Dc) : Rolled

    /** A plain check of an [ability], with no skill. */
    data class OfAbility(val ability: Ability, override val dc: Dc) : Rolled

    /**
     * A check against the dungeon [feature], as a secret door: the check the feature asks, made against the scene's [dc].
     * It names the feature, so the content must hold it.
     */
    data class AgainstFeature(val feature: ContentId, override val dc: Dc) : DndCheck {
        override val references: List<ContentId> get() = listOf(feature)
    }
}
