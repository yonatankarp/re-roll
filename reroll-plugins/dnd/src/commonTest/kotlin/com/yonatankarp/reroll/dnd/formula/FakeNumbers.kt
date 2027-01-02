package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.kernel.content.ContentId

/** A creature's numbers for a test: 10 in every ability, proficiency +2, DC 10, no levels and no scaling. */
class FakeNumbers(
    override val abilities: AbilityScores = abilityScores(),
    override val proficiency: Int = 2,
    override val spellSaveDc: Int = 10,
    private val classLevels: Map<ContentId, Int> = emptyMap(),
    private val scaling: Map<ScalingKey, Int> = emptyMap(),
    override val level: Int = 0,
) : Numbers {
    override fun classLevel(characterClass: ContentId): Int = classLevels[characterClass] ?: 0

    override fun scaling(key: ScalingKey): Int? = scaling[key]
}
