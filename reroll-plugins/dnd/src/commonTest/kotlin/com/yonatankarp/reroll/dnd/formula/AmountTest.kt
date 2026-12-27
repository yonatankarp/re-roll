package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.cleric3
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.divineSpark
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.fighter3
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.goblinScimitar
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.preserveLife
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.secondWind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AmountTest {
    @Test
    fun `a critical hit adds both faces rolled and the bonus once`() {
        // Given
        val expected = WithFaces(total = 9, facesLeft = emptyList())

        // When
        val actual = goblinScimitar.withFaces(3, 4, numbers = fighter3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amount rolls only the dice it needs`() {
        // Given
        val expected = WithFaces(total = 8, facesLeft = listOf(1))

        // When
        val actual = goblinScimitar.withFaces(6, 1, numbers = fighter3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `second wind at its best twice over is two tens and the level`() {
        // Given
        val expected = WithFaces(total = 23, facesLeft = emptyList())

        // When
        val actual = secondWind.withFaces(10, 10, numbers = fighter3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three scaled dice take three faces and leave the fourth`() {
        // Given
        val expected = WithFaces(total = 17, facesLeft = listOf(2))

        // When
        val actual = divineSpark.withFaces(8, 1, 5, 2, numbers = aClericWithSparkDice(3), times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature without the scaling number takes one face`() {
        // Given
        val expected = WithFaces(total = 9, facesLeft = listOf(8))

        // When
        val actual = divineSpark.withFaces(8, 8, numbers = fighter3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus alone takes no face`() {
        // Given
        val expected = WithFaces(total = 15, facesLeft = listOf(4))

        // When
        val actual = preserveLife.withFaces(4, numbers = cleric3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    // Nothing in the game rolls an amount no times over, as for D2's roll.
    @Test
    fun `rolling no times over or fewer is refused`() {
        // Given: a bonus alone and dice with a bonus
        val table = listOf(
            Triple(preserveLife, 0, "Dice are rolled at least once over, not 0 times"),
            Triple(preserveLife, -1, "Dice are rolled at least once over, not -1 times"),
            Triple(preserveLife, Int.MIN_VALUE, "Dice are rolled at least once over, not -2147483648 times"),
            Triple(goblinScimitar, 0, "Dice are rolled at least once over, not 0 times"),
            Triple(goblinScimitar, -1, "Dice are rolled at least once over, not -1 times"),
        )
        val expected = table.map { (_, _, message) -> message }

        // When
        val actual = table.map { (amount, times, _) ->
            assertFailsWith<IllegalArgumentException> { amount.roll(cleric3, ScriptedDice(listOf(3)), times) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    // An amount with neither dice nor a bonus says nothing.
    @Test
    fun `an amount of nothing cannot be built`() {
        // Given
        val expected = "An amount rolls dice, adds a bonus, or both"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Amount(null, null) }.message

        // Then
        assertEquals(expected, actual)
    }
}
