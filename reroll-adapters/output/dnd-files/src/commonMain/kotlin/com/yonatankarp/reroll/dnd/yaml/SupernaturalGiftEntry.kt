package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId

/** A supernatural gift, as a blessing or a charm, which a story grants a character; what it does is not played yet. */
class SupernaturalGiftEntry(override val id: ContentId, override val replaces: ContentId?, override val library: List<String>) : DndEntry {
    override val references: List<ContentId> get() = emptyList()
}
