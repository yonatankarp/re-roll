package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A subclass as its file holds it: its [name], the class it belongs to, and the features it grants at levels of that
 * class, by id, in the order written, and whether it is printed for the 2014 rules ([edition2014]).
 */
class SubclassEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val name: String,
    val characterClass: ContentId,
    grants: Map<Level, List<ContentId>>,
    val edition2014: Boolean = false,
) : DndEntry {
    val grants: Map<Level, List<ContentId>> = grants.mapValues { (_, features) -> features.toList() }

    override val references: List<ContentId> get() = listOf(characterClass) + grants.values.flatten()
}
