package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.check.toolKey
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * Whether [item] is the [tool]: the same entry, or an item of the same name, as the same tool printed by two books.
 * shortcut: any item named as the tool counts as it, since an item does not say it is a tool; upgrade when an item
 * knows its kind.
 */
internal fun Rulebook.sameTool(item: ContentId, tool: ContentId): Boolean {
    if (item == tool) return true
    val wanted = item(tool) ?: return false
    return item(item)?.let { toolKey(it.name) == toolKey(wanted.name) } == true
}

/**
 * Whether the character is proficient with [tool]: its first class's tools, its background's and those its features
 * give.
 * shortcut: a class taken later gives none of its tools, where multiclassing into some (a Rogue's Thieves' Tools, a
 * Bard's instrument) gives one; upgrade when a class says what it gives a multiclass character.
 */
internal fun CharacterBuild.proficientWith(tool: ContentId, rulebook: Rulebook): Boolean {
    val featured = passives.filterIsInstance<Passive.ToolProficiency>().flatMap { it.tools }
    return (levels.first().characterClass.tools + listOfNotNull(background.tool) + featured).any { rulebook.sameTool(it, tool) }
}
