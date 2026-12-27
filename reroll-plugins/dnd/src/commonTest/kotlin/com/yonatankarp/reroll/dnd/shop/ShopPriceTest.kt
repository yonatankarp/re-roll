package com.yonatankarp.reroll.dnd.shop

import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals

class ShopPriceTest {
    @Test
    fun `the merchant asks an item's own cost less the discount`() {
        // Given: the longsword's price at each discount
        val discounts = listOf(0, 1, 20, 33, 50, 99, 100)
        val stock = Shop.Stock(item("longsword"))
        val expected = listOf(1500, 1485, 1200, 1005, 750, 15, 0).map(Coins::of)

        // When
        val actual = discounts.map { tamSelling(stock, it).priceOf(stock, LONGSWORD) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stock price takes the place of the item's cost, less the same discount`() {
        // Given: a dagger stocked at 2 gold pieces and 5 silver, at each discount
        val discounts = listOf(0, 1, 20, 33, 50, 99, 100)
        val stock = Shop.Stock(item("dagger"), price = Coins.of(250))
        val expected = listOf(250, 248, 200, 168, 125, 3, 0).map(Coins::of)

        // When
        val actual = discounts.map { tamSelling(stock, it).priceOf(stock, DAGGER) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item with no price of its own sells at its stock price`() {
        // Given
        val stock = Shop.Stock(item("ring-of-protection"), price = Coins.of(25000))
        val expected = Coins.of(20000)

        // When
        val actual = tamSelling(stock, 20).priceOf(stock, RING_OF_PROTECTION)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item with no price and none in the stock has no price`() {
        // Given
        val stock = Shop.Stock(item("ring-of-protection"))
        val expected = null

        // When
        val actual = tamSelling(stock).priceOf(stock, RING_OF_PROTECTION)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a discounted price is rounded to the nearest copper, a half up`() {
        // Given: a price in copper, the discount, and what the merchant asks
        val table = listOf(
            Triple(1, 50, 1),
            Triple(3, 50, 2),
            Triple(7, 50, 4),
            Triple(5, 10, 5),
            Triple(15, 10, 14),
            Triple(25, 10, 23),
            Triple(5, 30, 4),
            Triple(2, 75, 1),
            Triple(50, 99, 1),
            Triple(150, 99, 2),
            Triple(1, 1, 1),
        )
        val expected = table.map { (_, _, asked) -> Coins.of(asked) }

        // When
        val actual = table.map { (price, discount, _) ->
            val stock = Shop.Stock(item("dagger"), price = Coins.of(price))
            tamSelling(stock, discount).priceOf(stock, DAGGER)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stock price of nothing is free`() {
        // Given
        val stock = Shop.Stock(item("longsword"), price = Coins.None)
        val expected = Coins.None

        // When
        val actual = tamSelling(stock).priceOf(stock, LONGSWORD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dearest item at the largest amount is priced without overflowing`() {
        // Given
        val stock = Shop.Stock(item("longsword"), price = Coins.of(Int.MAX_VALUE))
        val expected = Coins.of(2_126_008_811)

        // When
        val actual = tamSelling(stock, 1).priceOf(stock, LONGSWORD)

        // Then
        assertEquals(expected, actual)
    }
}
