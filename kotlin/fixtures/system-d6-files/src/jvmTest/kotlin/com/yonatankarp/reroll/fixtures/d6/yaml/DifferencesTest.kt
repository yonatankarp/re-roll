package com.yonatankarp.reroll.fixtures.d6.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

private const val PAST_INT = "Too big: expected int to be <=2147483647"

// Where d6 read here tells its author other than before, each a decision: a whole number is one the game can hold,
// and an encounter's id names it.
class DifferencesTest {
    @Test
    fun `a whole number d6 asks for is one the game can hold and is told only the bound it is past`() {
        // Given
        val expected: List<Pair<String, List<String>>> = listOf(
            "amount: 3000000000" to listOf("d6:gainLuck.amount: $PAST_INT"),
            "amount: 1e20" to listOf("d6:gainLuck.amount: $PAST_INT"),
            "amount: -1e20" to listOf("d6:gainLuck.amount: Too small: expected number to be >=1"),
            "atLeast: 3000000000" to listOf("d6:hasLuck.atLeast: $PAST_INT"),
            "atLeast: 1e20" to listOf("d6:hasLuck.atLeast: $PAST_INT"),
            "menace: 1e20" to listOf("0.menace: Too big: expected number to be <=6"),
            "menace: -1e20" to listOf("0.menace: Too small: expected number to be >=1"),
        )

        // When
        val actual = expected.map { (written, _) ->
            val storage = when (written.substringBefore(':')) {
                "amount" -> gainingLuck("{ $written }")
                "atLeast" -> askingLuck("{ $written }")
                else -> anAdventureWith(FOES, "{ id: 'a:foe/m', name: M, $written }")
            }
            written to storage.told().map { it.message }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter whose id is nothing or only spaces tabs or no break spaces is refused and the story cannot start it`() {
        // Given
        val storage = fighting(
            "{ id: '', foes: ['a:foe/x'] }", "{ id: '  ', foes: ['a:foe/x'] }", "{ id: \"\\t\", foes: ['a:foe/x'] }",
            "{ id: \"\\u00a0\", foes: ['a:foe/x'] }",
        )
        val expected = inAdventure(
            "encounters.yaml",
            "0.id: must not be blank", "1.id: must not be blank", "2.id: must not be blank", "3.id: must not be blank",
        ) +
            inAdventure("scenes.yaml", "unknown encounter \"e\"")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }
}
