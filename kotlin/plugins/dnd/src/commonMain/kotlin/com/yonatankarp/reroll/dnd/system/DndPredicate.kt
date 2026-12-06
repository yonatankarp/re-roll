package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.system.SystemPredicate

/** Something a story can ask the D&D rules about the run. */
sealed interface DndPredicate : SystemPredicate {
    /** Whether the player's character has Heroic Inspiration. */
    data object HasInspiration : DndPredicate
}
