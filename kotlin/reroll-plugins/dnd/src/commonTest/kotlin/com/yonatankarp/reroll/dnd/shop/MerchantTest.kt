package com.yonatankarp.reroll.dnd.shop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MerchantTest {
    @Test
    fun `a merchant is known by name`() {
        // Given
        val expected = "Tam the Peddler"

        // When
        val actual = Merchant.parse("Tam the Peddler")?.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blank name is no merchant`() {
        // Given
        val expected = listOf(null, null)

        // When
        val actual = listOf(Merchant.parse(""), Merchant.parse("  "))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking outright for a merchant with no name fails`() {
        // Given
        val expected = "A merchant has a name"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Merchant.of("") }.message

        // Then
        assertEquals(expected, actual)
    }
}
