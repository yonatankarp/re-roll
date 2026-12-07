package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A background as a build reads it: the three abilities its increase may raise, up to two
 * skills it gives, the [feat] it gives, if any, which the character takes without answering for it, and the [tool] a
 * character with it starts with, if any.
 */
class Background(abilities: Set<Ability>, skills: Set<Skill>, val feat: Feat?, val tool: ContentId? = null) {
    val abilities: Set<Ability> = abilities.toSet()
    val skills: Set<Skill> = skills.toSet()

    init {
        require(abilities.size == 3) { "A background lists three abilities, not ${abilities.size}" }
        require(skills.size <= 2) { "A background gives at most two skills, not ${skills.size}" }
    }
}
