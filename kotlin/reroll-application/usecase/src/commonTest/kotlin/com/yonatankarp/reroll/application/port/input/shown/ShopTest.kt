package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

class ShopTest {
    private val dagger = Shop.Ware("Dagger", "1d4 piercing", "2 gp", null, Option.Id("buy:dagger"))
    private val shield = Shop.Ware("Shield", "+2 AC", "10 gp", null, Option.Id("buy:shield"))
    private val leave = Option.Id("leave")

    @Test
    fun `a shop keeps what it sells to the party as it was whatever becomes of the list given`() {
        // Given
        val wares = mutableListOf(dagger)
        val shop = Shop("Tam the Peddler", "42 gp", wares, emptyList(), leave)
        val expected = listOf(dagger)

        // When
        wares += shield
        val actual = shop.buy

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shop keeps what it buys from the party as it was whatever becomes of the list given`() {
        // Given
        val wares = mutableListOf(dagger)
        val shop = Shop("Tam the Peddler", "42 gp", emptyList(), wares, leave)
        val expected = listOf(dagger)

        // When
        wares += shield
        val actual = shop.sell

        // Then
        assertEquals(expected, actual)
    }
}
