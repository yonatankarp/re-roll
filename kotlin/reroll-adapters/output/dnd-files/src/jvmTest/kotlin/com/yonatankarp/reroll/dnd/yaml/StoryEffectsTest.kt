package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals

// What D&D's effects and predicates in a story read as: gold written in gold pieces, a hundred copper each, and what is
// left out read as the rules' own default.
class StoryEffectsTest {
    @Test
    fun `treasure written with nothing finds no gold and no items`() {
        // Given
        val story = doing("dnd5.5e:treasure", "{}")
        val expected: List<DndEffect> = listOf(DndEffect.Treasure(Coins.None, emptyList(), Coins.None))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `treasure finds its gold, its items, and gold for each member of the party`() {
        // Given
        val story = doing("dnd5.5e:treasure", "{ gold: 12, items: ['srd52:item/dagger'], goldEach: 3 }")
        val expected: List<DndEffect> = listOf(DndEffect.Treasure(Coins.of(1200), listOf(srdItem("dagger")), Coins.of(300)))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `treasure holds up to 21474836 gold pieces, the most coins count`() {
        // Given
        val story = doing("dnd5.5e:treasure", "{ gold: 21474836 }")
        val expected: List<DndEffect> = listOf(DndEffect.Treasure(Coins.of(2147483600), emptyList()))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold is spent in gold pieces`() {
        // Given
        val story = doing("dnd5.5e:spendGold", "{ gold: 5 }")
        val expected: List<DndEffect> = listOf(DndEffect.SpendGold(Coins.of(500)))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shop sells at no discount unless one is written`() {
        // Given
        val story = doing("dnd5.5e:shop", "{ merchant: Tam, stock: [{ item: 'srd52:item/dagger' }] }")
        val expected: List<DndEffect> = listOf(DndEffect.VisitShop(Shop(Merchant.of("Tam"), listOf(Shop.Stock(srdItem("dagger"))), 0)))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shop sells at the discount written`() {
        // Given
        val story = doing("dnd5.5e:shop", "{ merchant: Tam, stock: [{ item: 'srd52:item/dagger' }], discount: 20 }")
        val expected: List<DndEffect> = listOf(DndEffect.VisitShop(Shop(Merchant.of("Tam"), listOf(Shop.Stock(srdItem("dagger"))), 20)))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stock price in gold pieces is rounded to the nearest copper, a half up, and its quantity kept`() {
        // Given
        val story = doing(
            "dnd5.5e:shop",
            "{ merchant: Tam, stock: [{ item: 'srd52:item/dagger', price: 12.345 }, " +
                "{ item: 'srd52:item/shield', price: 0.005, quantity: 2 }] }",
        )
        val stock = listOf(
            Shop.Stock(srdItem("dagger"), price = Coins.of(1235)),
            Shop.Stock(srdItem("shield"), price = Coins.of(1), quantity = 2),
        )
        val expected: List<DndEffect> = listOf(DndEffect.VisitShop(Shop(Merchant.of("Tam"), stock)))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party is caught unaware`() {
        // Given
        val story = doing("dnd5.5e:surprise", "{ side: party }")
        val expected: List<DndEffect> = listOf(DndEffect.Surprise(Actor.Side.Party))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the enemies are caught unaware`() {
        // Given
        val story = doing("dnd5.5e:surprise", "{ side: enemies }")
        val expected: List<DndEffect> = listOf(DndEffect.Surprise(Actor.Side.Enemy))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `experience points are awarded as written`() {
        // Given
        val story = doing("dnd5.5e:awardXp", "{ amount: 300 }")
        val expected: List<DndEffect> = listOf(DndEffect.AwardXp(300))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion is drunk by its id`() {
        // Given
        val story = doing("dnd5.5e:drink", "{ item: 'srd52:item/potion-of-healing' }")
        val expected: List<DndEffect> = listOf(DndEffect.Drink(srdItem("potion-of-healing")))

        // When
        val actual = story.parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice asks whether the player has heroic inspiration`() {
        // Given
        val story = asking("dnd5.5e:hasInspiration", "{}")
        val expected: List<DndPredicate> = listOf(DndPredicate.HasInspiration)

        // When
        val actual = story.parts().predicates

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice asks whether the party has so many gold pieces`() {
        // Given
        val story = asking("dnd5.5e:hasGold", "{ atLeast: 25 }")
        val expected: List<DndPredicate> = listOf(DndPredicate.HasGold(Coins.of(2500)))

        // When
        val actual = story.parts().predicates

        // Then
        assertEquals(expected, actual)
    }
}
