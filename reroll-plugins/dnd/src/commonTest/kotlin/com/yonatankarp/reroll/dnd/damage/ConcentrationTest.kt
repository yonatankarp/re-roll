package com.yonatankarp.reroll.dnd.damage

import kotlin.test.Test
import kotlin.test.assertEquals

class ConcentrationTest {
    @Test
    fun `the dc is half the damage but at least ten and at most thirty`() {
        // Given
        val table = listOf(
            -5 to 10, -4 to 10, -3 to 10, -2 to 10, -1 to 10, 0 to 10, 1 to 10, 2 to 10, 3 to 10, 4 to 10, 5 to 10,
            6 to
                10,
            7 to 10, 8 to 10, 9 to 10, 10 to 10, 11 to 10, 12 to 10, 13 to 10, 14 to 10, 15 to 10, 16 to 10,
            17 to
                10,
            18 to 10, 19 to 10, 20 to 10, 21 to 10, 22 to 11, 23 to 11, 24 to 12, 25 to 12, 26 to 13, 27 to 13,
            28
                to 14,
            29 to 14, 30 to 15, 31 to 15, 32 to 16, 33 to 16, 34 to 17, 35 to 17, 36 to 18, 37 to 18, 38 to 19,
            39 to 19, 40 to 20, 41 to 20, 42 to 21, 43 to 21, 44 to 22, 45 to 22, 46 to 23, 47 to 23, 48 to 24,
            49 to
                24,
            50 to 25, 51 to 25, 52 to 26, 53 to 26, 54 to 27, 55 to 27, 56 to 28, 57 to 28, 58 to 29, 59 to 29,
            60
                to 30,
            61 to 30, 62 to 30, 63 to 30, 64 to 30, 65 to 30, 66 to 30, 67 to 30, 68 to 30, 69 to 30, 70 to 30,
            100 to 30, 1000 to 30,
        )
        val expected = table.map { (_, dc) -> dc }

        // When
        val actual = table.map { (damage, _) -> concentrationDc(damage) }

        // Then
        assertEquals(expected, actual)
    }
}
