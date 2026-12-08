package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId

/** What a d6 plugin declares: the foes an encounter can hold, and the tricks they play. */
sealed interface D6Entry : ContentEntry {
    /** A foe, and the [trick] it plays, if any, which is what it names. */
    data class Foe(override val id: ContentId, override val replaces: ContentId?, val trick: ContentId?) : D6Entry {
        override val references: List<ContentId> get() = listOfNotNull(trick)
    }

    /** A trick a foe can play. It names nothing. */
    data class Trick(override val id: ContentId, override val replaces: ContentId?) : D6Entry {
        override val references: List<ContentId> get() = emptyList()
    }
}
