package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// A rule system reads each value of an item as what it is: true and false told apart, whatever their case.
class ContentValuesTest {
    @Test
    fun `a system reads true and false apart`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            file(
                "plugins/rules/p/cards/a.yaml",
                "- { id: p:card/dull, name: dull, shiny: false }\n- { id: p:card/bright, name: bright, shiny: true }\n" +
                    "- { id: p:card/plain, name: plain }\n- { id: p:card/caps, name: caps, shiny: FALSE }\n" +
                    "- { id: p:card/loud, name: loud, shiny: True }\n",
            )
        }
        val expected = mapOf(
            "p:card/dull" to false,
            "p:card/bright" to true,
            "p:card/plain" to null,
            "p:card/caps" to false,
            "p:card/loud" to true,
        )

        // When
        val actual = storage.content("p").cards(expected.keys.toList()).mapValues { it.value?.shiny }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text that reads as true is not true`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            file(
                "plugins/rules/p/cards/a.yaml",
                "- { id: p:card/a, name: a, shiny: yes }\n- { id: p:card/b, name: b, shiny: 1 }\n" +
                    "- { id: p:card/c, name: c, shiny: 'true' }\n",
            )
        }
        val expected = listOf(
            issue("p", "plugins/rules/p/cards/a.yaml", "0.shiny: Invalid input: expected boolean, received string"),
            issue("p", "plugins/rules/p/cards/a.yaml", "1.shiny: Invalid input: expected boolean, received number"),
            issue("p", "plugins/rules/p/cards/a.yaml", "2.shiny: Invalid input: expected boolean, received string"),
        )

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }
}
