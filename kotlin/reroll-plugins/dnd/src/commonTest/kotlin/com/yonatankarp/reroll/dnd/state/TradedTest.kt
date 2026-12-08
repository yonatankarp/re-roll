package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val TAM = Merchant.of("Tam the Peddler")
private val BO = Merchant.of("Bo")
private val THIEVES_TOOLS = item("thieves-tools")

private fun bought(item: ContentId, price: Coins, stowed: Boolean = false, from: Merchant = TAM) =
    DndEvent.Traded(HERO, from, item, price, bought = true, stowed = stowed)

private fun sold(item: ContentId, price: Coins) =
    DndEvent.Traded(HERO, TAM, item, price, bought = false, stowed = false)

class TradedTest {
    @Test
    fun `a purchase is carried at hand and paid for from the purse`() {
        // Given
        val state = DndState(listOf(hero(inventory = carrying(listOf(LONGSWORD)))), gold(120))
        val expected = DndState(
            listOf(hero(inventory = carrying(listOf(LONGSWORD, HEALING_POTION)))),
            gold(80),
            shopBought = mapOf(TAM to listOf(HEALING_POTION)),
        )

        // When
        val actual = state.after(bought(HEALING_POTION, gold(40)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bought gear goes in the pack`() {
        // Given
        val state = DndState(listOf(hero(inventory = carrying(listOf(LONGSWORD), stowed = listOf(DAGGER)))), gold(40))
        val expected = carrying(listOf(LONGSWORD, SHIELD), stowed = listOf(DAGGER, SHIELD))

        // When
        val actual = state.after(bought(SHIELD, gold(8), stowed = true)).actors.getValue(HERO).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what each merchant sold is kept apart, in the order bought`() {
        // Given
        val state = DndState(listOf(hero()), gold(200), shopBought = mapOf(TAM to listOf(HEALING_POTION)))
        val expected = mapOf(TAM to listOf(HEALING_POTION, SHIELD, HEALING_POTION), BO to listOf(DAGGER))

        // When
        val actual = state.after(
            bought(SHIELD, gold(10)),
            bought(DAGGER, gold(2), from = BO),
            bought(HEALING_POTION, gold(50)),
        ).shopBought

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sale pays into the purse to the copper and counts against no stock`() {
        // Given
        val state = DndState(
            listOf(hero(inventory = carrying(listOf(THIEVES_TOOLS)))),
            gold(40),
            shopBought = mapOf(TAM to listOf(HEALING_POTION)),
        )
        val expected = DndState(listOf(hero()), Coins.of(5250), shopBought = mapOf(TAM to listOf(HEALING_POTION)))

        // When
        val actual = state.after(sold(THIEVES_TOOLS, Coins.of(1250)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a purse a copper short of ten gold pieces sells for a copper and buys for all but a copper`() {
        // Given
        val state = DndState(listOf(hero(inventory = carrying(listOf(THIEVES_TOOLS)))), Coins.of(999))
        val expected = Coins.of(1)

        // When
        val actual = state.after(sold(THIEVES_TOOLS, Coins.of(1)), bought(DAGGER, Coins.of(999))).gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `selling an item with a copy in the pack sells that copy and keeps the one at hand`() {
        // Given
        val creature = hero(inventory = carrying(listOf(LONGSWORD, SHIELD, SHIELD), stowed = listOf(SHIELD)))
        val expected = carrying(listOf(LONGSWORD, SHIELD))

        // When
        val actual = DndState(listOf(creature)).after(sold(SHIELD, gold(5))).actors.getValue(HERO).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item at hand can be sold`() {
        // Given
        val creature = hero(inventory = carrying(listOf(LONGSWORD, SHIELD), stowed = listOf(DAGGER)))
        val expected = carrying(listOf(LONGSWORD), stowed = listOf(DAGGER))

        // When
        val actual = DndState(listOf(creature)).after(sold(SHIELD, gold(5))).actors.getValue(HERO).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only what is bought can go in the pack`() {
        // Given
        val expected = "Only what is bought goes in the pack"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            DndEvent.Traded(HERO, TAM, SHIELD, gold(5), bought = false, stowed = true)
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
