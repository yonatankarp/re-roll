package com.yonatankarp.reroll.dnd.creature

import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.kernel.content.ContentId

/** A creature's numbers as the rules work them out, and the actions it knows. */
class Stats internal constructor(
    override val abilities: AbilityScores,
    override val proficiency: Int,
    val maxHp: Int,
    val armorClass: Int,
    actions: List<KnownAction>,
) : Numbers {
    val actions: List<KnownAction> = actions.toList()

    /** 8 plus the proficiency bonus: no creature these numbers come from casts with an ability yet. */
    override val spellSaveDc: Int get() = SPELL_SAVE_BASE + proficiency

    /** None: these numbers come from no class. */
    override fun classLevel(characterClass: ContentId): Int = 0

    /** None: these numbers come from no class's level table. */
    override fun scaling(key: ScalingKey): Int? = null
}

private const val SPELL_SAVE_BASE = 8
