package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

class ComponentsTest {
    @Test
    fun `modules sit in their layer and packages in their module with one edge per pair of modules`() {
        // Given
        val town = PackageGraph(
            mapOf(
                "town/inn" to listOf(
                    aSourceFile("inn.hall", "import $ROOT.inn.kitchen.Bread\nimport $ROOT.market.stall.Apple"),
                    aSourceFile("inn.kitchen", "import $ROOT.market.stall.Apple"),
                ),
                "town/market" to listOf(aSourceFile("market.stall", "")),
                "fields/farm" to listOf(aSourceFile("farm.barn", "import $ROOT.market.stall.Apple")),
            ),
        )
        val named = Settings(layers = mapOf("town" to "The town"), domains = mapOf("town/inn" to "Food and beds"))
        val expected = """
            flowchart BT
                subgraph layer_fields["fields"]
                    subgraph module_fields_farm["fields/farm"]
                        package_farm_barn["barn"]
                    end
                end
                subgraph layer_town["The town"]
                    subgraph module_town_inn["Food and beds — town/inn"]
                        package_inn_hall["hall"]
                        package_inn_kitchen["kitchen"]
                        package_inn_hall --> package_inn_kitchen
                    end
                    subgraph module_town_market["town/market"]
                        package_market_stall["stall"]
                    end
                end
                module_fields_farm --> module_town_market
                module_town_inn --> module_town_market
        """.trimIndent()

        // When
        val actual = components(town, named)

        // Then
        assertEquals(expected, actual)
    }
}
