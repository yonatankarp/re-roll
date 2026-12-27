package com.yonatankarp.reroll.dnd.treasure

import kotlin.test.Test
import kotlin.test.assertEquals

class CoinsToldTest {
    @Test
    fun `coins are told as the gold, silver and copper pieces there are`() {
        // Given: each amount in copper, and how it is told
        val table = listOf(
            0 to "0 gp",
            1 to "1 cp",
            7 to "7 cp",
            10 to "1 sp",
            11 to "1 sp, 1 cp",
            50 to "5 sp",
            100 to "1 gp",
            101 to "1 gp, 1 cp",
            110 to "1 gp, 1 sp",
            1205 to "12 gp, 5 cp",
            1250 to "12 gp, 5 sp",
            10099 to "100 gp, 9 sp, 9 cp",
            123456 to "1234 gp, 5 sp, 6 cp",
        )
        val expected = table.map { (_, told) -> told }

        // When
        val actual = table.map { (copper, _) -> Coins.of(copper).toString() }

        // Then
        assertEquals(expected, actual)
    }
}
