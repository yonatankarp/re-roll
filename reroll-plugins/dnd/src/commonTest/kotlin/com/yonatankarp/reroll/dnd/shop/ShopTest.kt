package com.yonatankarp.reroll.dnd.shop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ShopTest {
    @Test
    fun `a discount past the whole price is refused`() {
        // Given
        val expected = "A discount is 0 to 100 percent, not 101"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Shop(TAM, listOf(Shop.Stock(item("dagger"))), 101)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a discount below nothing is refused`() {
        // Given
        val expected = "A discount is 0 to 100 percent, not -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Shop(TAM, listOf(Shop.Stock(item("dagger"))), -1)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shop with nothing to sell is refused`() {
        // Given
        val expected = "Tam the Peddler has something to sell"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Shop(TAM, emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a merchant stocks at least one of a limited item`() {
        // Given
        val expected = "A merchant stocks at least 1 of srd52:item/dagger, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Shop.Stock(item("dagger"), quantity = 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shop keeps its stock as it was given`() {
        // Given
        val given = mutableListOf(Shop.Stock(item("dagger")))
        val shop = Shop(TAM, given)
        val expected = listOf(Shop.Stock(item("dagger")))

        // When
        given += Shop.Stock(item("longsword"))
        val actual = shop.stock

        // Then
        assertEquals(expected, actual)
    }
}
