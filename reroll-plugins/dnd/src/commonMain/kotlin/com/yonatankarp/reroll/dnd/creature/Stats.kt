package com.yonatankarp.reroll.dnd.creature

import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A creature's numbers as the rules work them out, the actions it knows, how many attacks its Multiattack makes, and,
 * for a printed Multiattack, the attacks each chosen attack makes (null without one).
 */
class Stats internal constructor(
    override val abilities: AbilityScores,
    override val proficiency: Int,
    val maxHp: Int,
    val armorClass: Int,
    val actions: List<KnownAction>,
    val multiattack: Int,
    val routines: Map<KnownAction.Id, List<KnownAction.Id>>?,
) : Numbers {
    /** 8 plus the proficiency bonus: no creature these numbers come from casts with an ability yet. */
    override val spellSaveDc: Int get() = SPELL_SAVE_BASE + proficiency

    /** None: these numbers come from no character. */
    override val level: Int get() = 0

    /** None: these numbers come from no class. */
    override fun classLevel(characterClass: ContentId): Int = 0

    /** None: these numbers come from no class's level table. */
    override fun scaling(key: ScalingKey): Int? = null
}

private const val SPELL_SAVE_BASE = 8
