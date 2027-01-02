package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.kernel.content.ContentId

/** What a formula may read of the creature it is worked out for. */
interface Numbers {
    val abilities: AbilityScores

    /** The creature's proficiency bonus, from its level or its stat block. */
    val proficiency: Int

    /** The DC of the creature's spells' saving throws. */
    val spellSaveDc: Int

    /** The character's level, all its classes counted: 0 for a creature with no levels. */
    val level: Int

    /** The creature's levels in [characterClass]: 0 when it has none. */
    fun classLevel(characterClass: ContentId): Int

    /** The value [key] has at the creature's class levels, or null when no class of its gives one. */
    fun scaling(key: ScalingKey): Int?
}
