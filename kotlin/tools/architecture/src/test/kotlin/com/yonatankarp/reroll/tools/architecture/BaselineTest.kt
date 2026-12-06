package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

class BaselineTest {
    @Test
    fun `the baseline lists the module edges then each packages edges then the packages with none`() {
        // Given
        val town = PackageGraph(
            mapOf(
                "town/inn" to listOf(
                    aSourceFile("inn.hall", "import $ROOT.inn.kitchen.Bread\nimport $ROOT.market.stall.Apple"),
                    aSourceFile("inn.kitchen", ""),
                ),
                "town/market" to listOf(aSourceFile("market.stall", "")),
            ),
        )
        val expected = """
            modules: town/inn, town/market
            module: town/inn -> town/market
            inn.hall -> inn.kitchen, market.stall
            inn.kitchen, market.stall -> (none)
        """.trimIndent()

        // When
        val actual = baseline(town)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line longer than the page wraps under its first target`() {
        // Given
        val rooms = (1..12).map { "inn.room$it" }
        val inn = PackageGraph(
            mapOf(
                "inn" to listOf(aSourceFile("inn.hall", rooms.joinToString("\n") { "import $ROOT.$it.Bed" })) +
                    rooms.map { aSourceFile(it, "") },
            ),
        )
        val expected = """
            modules: inn
            inn.hall -> inn.room1, inn.room10, inn.room11, inn.room12, inn.room2, inn.room3, inn.room4, inn.room5, inn.room6,
                        inn.room7, inn.room8, inn.room9
            inn.room1, inn.room10, inn.room11, inn.room12, inn.room2, inn.room3, inn.room4, inn.room5, inn.room6, inn.room7,
            inn.room8, inn.room9 -> (none)
        """.trimIndent()

        // When
        val actual = baseline(inn)

        // Then
        assertEquals(expected, actual)
    }
}
