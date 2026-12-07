package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * An entry of a kind the rules do not play at all, as a condition's glossary text or a companion's stat block: kept by
 * its id, so what names it finds it, and told whole as not played yet.
 */
class UnplayedEntry(override val id: ContentId, override val replaces: ContentId?) : DndEntry {
    override val references: List<ContentId> get() = emptyList()

    override val notPlayed: List<NotPlayedYet> get() = listOf(NotPlayedYet("", id.kind))
}
