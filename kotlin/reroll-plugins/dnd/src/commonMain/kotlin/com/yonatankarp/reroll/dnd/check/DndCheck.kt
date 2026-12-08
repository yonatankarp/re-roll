package com.yonatankarp.reroll.dnd.check

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.kernel.check.Check

/** A check a scene asks of the player's character, against a [dc]. */
sealed interface DndCheck : Check {
    val dc: Dc

    /** A check with a [skill], made with the skill's ability. */
    data class OfSkill(val skill: Skill, override val dc: Dc) : DndCheck

    /** A plain check of an [ability], with no skill. */
    data class OfAbility(val ability: Ability, override val dc: Dc) : DndCheck
}
