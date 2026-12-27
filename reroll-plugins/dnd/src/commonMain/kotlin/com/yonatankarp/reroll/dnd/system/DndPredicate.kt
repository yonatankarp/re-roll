package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.system.SystemPredicate

/** Something a story can ask the D&D rules about the run. */
sealed interface DndPredicate : SystemPredicate {
    /** Whether the player's character has Heroic Inspiration. */
    data object HasInspiration : DndPredicate

    /** Whether the party has [atLeast] this much gold, as a price it can pay. */
    data class HasGold(val atLeast: Coins) : DndPredicate {
        init {
            require(atLeast > Coins.None) { "A price is more than nothing" }
        }
    }
}
