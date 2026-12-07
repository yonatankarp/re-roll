package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A subclass as its file holds it: its [name], the class it belongs to, and the features it grants at levels of that
 * class, by id, in the order written.
 */
class SubclassEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    val name: String,
    val characterClass: ContentId,
    grants: Map<Level, List<ContentId>>,
    notPlayed: List<NotPlayedYet>,
) : DndEntry {
    val grants: Map<Level, List<ContentId>> = grants.mapValues { (_, features) -> features.toList() }

    override val notPlayed: List<NotPlayedYet> = notPlayed.toList()

    override val references: List<ContentId> get() = listOf(characterClass) + grants.values.flatten()
}
