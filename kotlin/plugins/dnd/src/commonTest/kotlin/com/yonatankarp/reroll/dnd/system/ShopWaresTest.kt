package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.gold
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val PLAYER = ActorId.PLAYER

class ShopWaresTest {
    @Test
    fun `with 12 gold pieces the fighter can buy what costs no more and sell what it carries`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withGold(gold(12))
        val expected = Question(
            "dnd5.5e:shop:0",
            PLAYER,
            "Tam the Peddler shows you the wares. You have 12 gp.",
            listOf(
                LEAVE,
                buy(SrdItems.dagger, "Dagger", "2 gp"),
                buy(SrdItems.shortsword, "Shortsword", "10 gp"),
                buy(SrdItems.leatherArmor, "Leather Armor", "10 gp"),
                buy(SrdItems.shield, "Shield", "10 gp"),
            ) + THE_FIGHTERS_SALES,
        )

        // When
        val actual = run.shownWares().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with 60 gold pieces everything Tam sells is on offer`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withGold(gold(60))
        val expected = listOf(
            LEAVE,
            buy(SrdItems.potionOfHealing, "Potion of Healing", "50 gp"),
            buy(SrdItems.dagger, "Dagger", "2 gp"),
            buy(SrdItems.shortsword, "Shortsword", "10 gp"),
            buy(SrdItems.shortbow, "Shortbow", "25 gp"),
            buy(SrdItems.leatherArmor, "Leather Armor", "10 gp"),
            buy(SrdItems.shield, "Shield", "10 gp"),
        ) + THE_FIGHTERS_SALES

        // When
        val actual = run.shownWares().options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend's price takes a fifth off everything, the potion too, kept to the copper`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withGold(gold(60))
        val expected = listOf(
            LEAVE,
            buy(SrdItems.potionOfHealing, "Potion of Healing", "40 gp"),
            buy(SrdItems.dagger, "Dagger", "1 gp, 6 sp"),
            buy(SrdItems.shortsword, "Shortsword", "8 gp"),
            buy(SrdItems.shortbow, "Shortbow", "20 gp"),
            buy(SrdItems.leatherArmor, "Leather Armor", "8 gp"),
            buy(SrdItems.shield, "Shield", "8 gp"),
        ) + THE_FIGHTERS_SALES

        // When
        val actual = run.shownWares(TAMS_FRIENDLY_SHOP).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party with no gold can only leave or sell`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = Question(
            "dnd5.5e:shop:0",
            PLAYER,
            "Tam the Peddler shows you the wares. You have 0 gp.",
            listOf(LEAVE) + THE_FIGHTERS_SALES,
        )

        // When
        val actual = run.shownWares().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a purse a copper short of the cheapest price buys nothing`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withGold(Coins.of(199))
        val expected = Question(
            "dnd5.5e:shop:0",
            PLAYER,
            "Tam the Peddler shows you the wares. You have 1 gp, 9 sp, 9 cp.",
            listOf(LEAVE) + THE_FIGHTERS_SALES,
        )

        // When
        val actual = run.shownWares().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what has no price is never offered for sale, and two of a kind are offered once`() {
        // Given
        val carried = with(SrdItems) { listOf(ringOfProtection, scrollOfMagicMissile, potionOfHealing, potionOfHealing) }
        val run = aRunAs(SRD_FIGHTER).withFound(carried).withGold(gold(2))
        val expected = listOf(LEAVE, buy(SrdItems.dagger, "Dagger", "2 gp")) + THE_FIGHTERS_SALES +
            sell(SrdItems.potionOfHealing, "Potion of Healing", "25 gp")

        // When
        val actual = run.shownWares().options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item with no price of its own sells at its stock price`() {
        // Given
        val shop = Shop(TAM, listOf(Shop.Stock(SrdItems.ringOfProtection, price = gold(250))))
        val run = aRunAs(SRD_FIGHTER).withGold(gold(300))
        val expected = listOf(LEAVE, buy(SrdItems.ringOfProtection, "Ring of Protection", "250 gp")) + THE_FIGHTERS_SALES

        // When
        val actual = run.shownWares(shop).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stock with no price at all is a mistake in the content`() {
        // Given
        val shop = Shop(TAM, listOf(Shop.Stock(SrdItems.ringOfProtection)))
        val run = aRunAs(SRD_FIGHTER).withGold(gold(3))
        val expected = "srd52:item/ring-of-protection has no cost: give it a price in the stock"

        // When
        val actual = assertFailsWith<IllegalStateException> { run.shownWares(shop) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `visiting a shop shows its wares`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(DndFrame.ShopStep(0, TAMS_SHOP))

        // When
        val actual = run.applying(DndEffect.VisitShop(TAMS_SHOP)).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shop names its stock as the content it needs`() {
        // Given
        val expected = with(SrdItems) { listOf(potionOfHealing, dagger, shortsword, shortbow, leatherArmor, shield) }

        // When
        val actual = DndEffect.VisitShop(TAMS_SHOP).references

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy leaves a shop`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withGold(gold(60))
        val expected = LEAVE.id

        // When
        val actual = THE_RULES.decidePolicy(run.shownWares(), run, noDice())

        // Then
        assertEquals(expected, actual)
    }
}
