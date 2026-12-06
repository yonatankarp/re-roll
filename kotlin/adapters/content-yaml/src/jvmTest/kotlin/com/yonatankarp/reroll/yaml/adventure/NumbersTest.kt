package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

// A whole number is a finite number with nothing after its point, and one the game can hold: from -2147483648 to
// 2147483647. The old engine holds any whole number up to 9007199254740991 either way, so a number between the two
// bounds is refused here and taken there, and one past both is told the bound of this game: a recorded difference.
class NumbersTest {
    private fun anNpcOfEachAttitude(attitudes: List<String>) = anAdventureWith(
        "npcs.yaml",
        attitudes.withIndex().joinToString("") { (place, it) -> "- { id: n$place, name: N, pronouns: p, motive: m, attitude: $it }\n" },
    )

    @Test
    fun `a number that is not whole or not finite is no whole number`() {
        // Given
        val storage = anNpcOfEachAttitude(listOf(".inf", "-.inf", ".nan", "1.5", "2147483647", "-2147483648", "'1'"))
        val expected = inAdventure(
            "npcs.yaml",
            "0.attitude: Invalid input: expected number, received Infinity",
            "1.attitude: Invalid input: expected number, received -Infinity",
            "2.attitude: Invalid input: expected number, received NaN",
            "3.attitude: Invalid input: expected int, received number",
            "6.attitude: Invalid input: expected number, received string",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole number past what the game holds is told the bound it is past`() {
        // Given
        val storage = anNpcOfEachAttitude(
            listOf("9007199254740992", "-9007199254740992", "1e10", "2147483648", "-2147483649"),
        )
        val expected = inAdventure(
            "npcs.yaml",
            "0.attitude: Too big: expected int to be <=2147483647",
            "1.attitude: Too small: expected int to be >=-2147483648",
            "2.attitude: Too big: expected int to be <=2147483647",
            "3.attitude: Too big: expected int to be <=2147483647",
            "4.attitude: Too small: expected int to be >=-2147483648",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    // Being past the bound breaks a rule of whole numbers, as being too small does; it does not make the value no
    // number, so a choice is still read as the choice it asks to be, and the number told at its place.
    @Test
    fun `a whole number past what the game holds in a choice is told at its place`() {
        // Given
        val storage = anAdventureWith(
            "scenes.yaml",
            aSceneOfChoices(listOf("{ label: Go, effects: [{ kind: advanceClock, clock: c, by: 9007199254740992 }, $TO_END] }")),
        )
        val expected = inAdventure("scenes.yaml", "0.choices.0.effects.0.by: Too big: expected int to be <=2147483647") +
            inAdventure("adventure.yaml", "unknown scene \"start\"") + inAdventure(
                "scenes.yaml",
                "scene \"end\" is unreachable",
                "no reachable ending: at least one scene must have no choices",
            )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }
}
