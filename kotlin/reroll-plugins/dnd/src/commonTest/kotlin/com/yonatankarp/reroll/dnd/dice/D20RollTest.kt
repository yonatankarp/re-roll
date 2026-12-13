package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// Each d20 is rolled with dice that show the faces given in turn, and read as the face that counts and the faces left
// unrolled.
class D20RollTest {
    @Test
    fun `a plain d20 is one die`() {
        // Given
        val dice = ScriptedDice(listOf(7, 20))
        val expected = D20Read(natural = 7, facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.None).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage and disadvantage cancel and one die is rolled`() {
        // Given
        val edge = Edge.of(advantage = true, disadvantage = true)
        val dice = ScriptedDice(listOf(7, 20))
        val expected = D20Read(natural = 7, facesLeft = listOf(20))

        // When
        val actual = dice.d20(edge).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage rolls two dice and the higher counts`() {
        // Given
        val dice = ScriptedDice(listOf(7, 20, 3))
        val expected = D20Read(natural = 20, facesLeft = listOf(3))

        // When
        val actual = dice.d20(Edge.Advantage).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage counts the higher die when it falls first`() {
        // Given
        val dice = ScriptedDice(listOf(20, 7, 3))
        val expected = D20Read(natural = 20, facesLeft = listOf(3))

        // When
        val actual = dice.d20(Edge.Advantage).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disadvantage rolls two dice and the lower counts`() {
        // Given
        val dice = ScriptedDice(listOf(7, 20, 3))
        val expected = D20Read(natural = 7, facesLeft = listOf(3))

        // When
        val actual = dice.d20(Edge.Disadvantage).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disadvantage counts the lower die when it falls second`() {
        // Given
        val dice = ScriptedDice(listOf(20, 7, 3))
        val expected = D20Read(natural = 7, facesLeft = listOf(3))

        // When
        val actual = dice.d20(Edge.Disadvantage).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 stands`() {
        // Given
        val dice = ScriptedDice(listOf(1, 20))
        val expected = D20Read(natural = 1, facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.None).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }
}
