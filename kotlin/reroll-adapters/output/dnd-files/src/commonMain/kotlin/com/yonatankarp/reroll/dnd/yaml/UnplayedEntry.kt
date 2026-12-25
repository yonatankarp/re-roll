package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * An entry of a kind the rules do not play at all, as a condition's glossary text or a companion's stat block: kept by
 * its id, so what names it finds it, and told whole as not played yet as it is read, unless it is a condition the rules
 * build in.
 */
class UnplayedEntry(override val id: ContentId, override val replaces: ContentId?, override val library: List<String>) : DndEntry {
    override val references: List<ContentId> get() = emptyList()
}
