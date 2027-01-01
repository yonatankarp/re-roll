package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A background as a build reads it: its [id], the abilities its increase may raise, in the order it lists them, three,
 * or all six for an older book's background whose increase goes to any ability; up to two skills it gives; the [feat]
 * it gives, if any, which the character takes without answering for it; the [tool] a character with it starts with,
 * if any; and the [choices] it asks as a character with it is made, in the order it asks them, as an older book's
 * background asks for an origin feat of the player's choice.
 */
class Background(
    val id: ContentId,
    abilities: Set<Ability>,
    skills: Set<Skill>,
    val feat: Feat?,
    val tool: ContentId? = null,
    choices: List<OriginChoice> = emptyList(),
) {
    val choices: List<OriginChoice> = choices.toList()

    val abilities: Set<Ability> = abilities.toSet()
    val skills: Set<Skill> = skills.toSet()

    init {
        require(abilities.size == LISTED || abilities.size == Ability.entries.size) {
            "A background lists three abilities or all six, not ${abilities.size}"
        }
        require(skills.size <= 2) { "A background gives at most two skills, not ${skills.size}" }
    }

    /** Whether a character with it takes a feat by it: its own, or one it asks the player to choose. */
    val givesAFeat: Boolean get() = feat != null || choices.any { it is OriginChoice.Feat }

    /** The content names each background once, so two with the same id are the same background. */
    override fun equals(other: Any?): Boolean = other is Background && other.id == id

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "Background($id)"
}

/** The abilities a background of the current books lists. */
private const val LISTED = 3
