package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A background as its file holds it: the abilities its increase may raise and the skills it gives, each in the order
 * written, the [feat] it gives, by id, and the [tool] a character with it starts with, by the tool's name.
 */
class BackgroundEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    abilities: List<Ability>,
    skills: List<Skill>,
    val feat: ContentId?,
    val tool: String?,
    notPlayed: List<NotPlayedYet>,
) : DndEntry {
    val abilities: List<Ability> = abilities.toList()

    val skills: List<Skill> = skills.toList()

    override val notPlayed: List<NotPlayedYet> = notPlayed.toList()

    override val references: List<ContentId> get() = listOfNotNull(feat)
}
