package com.yonatankarp.reroll.fixtures.d6.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

private const val PAST_INT = "Too big: expected int to be <=2147483647"

// Where d6 read here tells its author other than before, each a decision: a whole number is one the game can hold,
// an entry that plays as another is read alone, and an encounter's id names it.
class DifferencesTest {
    @Test
    fun `a whole number d6 asks for is one the game can hold and is told only the bound it is past`() {
        // Given
        val expected = listOf(
            "d6:gainLuck.amount: $PAST_INT",
            "d6:gainLuck.amount: $PAST_INT",
            "d6:gainLuck.amount: Too small: expected number to be >=1",
            "d6:hasLuck.atLeast: $PAST_INT",
            "d6:hasLuck.atLeast: $PAST_INT",
            "0.menace: Too big: expected number to be <=6",
            "0.menace: Too small: expected number to be >=1",
        )

        // When
        val actual = (
            listOf("3000000000", "1e20", "-1e20").map { gainingLuck("{ amount: $it }") } +
                listOf("3000000000", "1e20").map { askingLuck("{ atLeast: $it }") } +
                listOf("1e20", "-1e20").map { anAdventureWith(FOES, "{ id: 'a:foe/m', name: M, menace: $it }") }
            ).flatMap { storage -> storage.told().map { it.message } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that plays as another is read alone and told the keys it leaves out`() {
        // Given
        val storage = anAdventureWith(
            FOES,
            A_FOE,
            "{ id: 'a:foe/p', playsAs: 'a:foe/x' }",
            "{ id: 'a:foe/q', playsAs: 'a:foe/x', name: Q, menace: 9 }",
        )
        val expected = inAdventure(
            FOES,
            "1.name: Invalid input: expected string, received undefined",
            "1.menace: Invalid input: expected number, received undefined",
            "2.menace: Too big: expected number to be <=6",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter whose id is nothing or spaces is refused and the story cannot start it`() {
        // Given
        val storage = fighting("{ id: '', foes: ['a:foe/x'] }", "{ id: '  ', foes: ['a:foe/x'] }")
        val expected = inAdventure("encounters.yaml", "0.id: must not be blank", "1.id: must not be blank") +
            inAdventure("scenes.yaml", "unknown encounter \"e\"")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }
}
