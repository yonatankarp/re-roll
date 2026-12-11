package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.SystemEffect

/** Something a story can make the D&D rules do. */
sealed interface DndEffect : SystemEffect {
    /** The player's character gains Heroic Inspiration. */
    data object GrantInspiration : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /**
     * The party finds [gold], and [goldEach] more for each living member, as "150 GP each", and the player's character
     * takes the [items], then chooses what of them to put on.
     */
    class Treasure(val gold: Coins, items: List<ContentId>, val goldEach: Coins = Coins.None) : DndEffect {
        val items: List<ContentId> = items.toList()

        override val references: List<ContentId> get() = items

        override fun equals(other: Any?): Boolean =
            other is Treasure && other.gold == gold && other.items == items && other.goldEach == goldEach

        override fun hashCode(): Int = listOf(gold, items, goldEach).hashCode()

        override fun toString(): String = "Treasure(gold=$gold, items=$items, goldEach=$goldEach)"
    }

    /** The party pays [gold], or all it has when that is less: gate the choice with [DndPredicate.HasGold]. */
    data class SpendGold(val gold: Coins) : DndEffect {
        init {
            require(gold > Coins.None) { "A price is more than nothing" }
        }

        override val references: List<ContentId> get() = emptyList()
    }

    /** The player trades at [shop], buying and selling until leaving. */
    data class VisitShop(val shop: Shop) : DndEffect {
        override val references: List<ContentId> get() = shop.stock.map { it.item }
    }

    /** The party takes a Short Rest: an hour, spending Hit Dice to heal. */
    data object ShortRest : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The party takes a Long Rest: eight hours, and back to full health. */
    data object LongRest : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The [caught] side is caught unaware in the party's next fight, as after a Stealth check. */
    data class Surprise(val caught: Actor.Side) : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The player's character earns [amount] Experience Points, and the party goes up a level for each level it reaches. */
    data class AwardXp(val amount: Int) : DndEffect {
        init {
            require(amount >= 1) { "An award is 1 Experience Point or more, not $amount" }
        }

        override val references: List<ContentId> get() = emptyList()
    }

    /** A milestone: the player's character earns the points that reach its next level, at least 1, as [AwardXp] would. */
    data object LevelUp : DndEffect {
        override val references: List<ContentId> get() = emptyList()
    }

    /** The player's character drinks the [potion] it carries. */
    data class Drink(val potion: ContentId) : DndEffect {
        override val references: List<ContentId> get() = listOf(potion)
    }

    /** The player's character makes [change] to its gear, as from its sheet between a scene's choices. */
    data class ChangeGear(val change: GearChoice.Change) : DndEffect {
        override val references: List<ContentId> get() = listOf(change.item)
    }
}
