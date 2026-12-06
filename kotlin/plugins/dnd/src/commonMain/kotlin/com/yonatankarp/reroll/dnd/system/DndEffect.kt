package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.SystemEffect

/** Something a story can make the D&D rules do. */
sealed interface DndEffect : SystemEffect {
    /** The player's character gains Heroic Inspiration. */
    data object GrantInspiration : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }
}
