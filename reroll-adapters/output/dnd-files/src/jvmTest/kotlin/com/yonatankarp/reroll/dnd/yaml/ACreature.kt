package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A creature whose numbers tell each part of a formula apart: Strength 12, Dexterity 16, Constitution 14,
 * Intelligence 8, Wisdom 18 and Charisma 10, a Proficiency Bonus of 3, a spell save DC of 15, level 7 with seven
 * levels in each class, and a scaling number of 4 for every key.
 */
object ACreature : Numbers {
    override val abilities: AbilityScores = AbilityScores(
        Ability.Score.of(12), Ability.Score.of(16), Ability.Score.of(14), Ability.Score.of(8), Ability.Score.of(18), Ability.Score.of(10),
    )
    override val proficiency: Int get() = 3
    override val spellSaveDc: Int get() = 15
    override val level: Int get() = 7

    override fun classLevel(characterClass: ContentId): Int = 7

    override fun scaling(key: ScalingKey): Int = 4
}
