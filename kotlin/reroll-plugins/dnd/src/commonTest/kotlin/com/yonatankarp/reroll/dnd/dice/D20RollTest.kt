package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// Each d20 is rolled with dice that show the faces given in turn, and read as the die that counts, the dice as they
// stand after any rolling again, and the faces left unrolled.
class D20RollTest {
    @Test
    fun `a plain d20 is one die`() {
        // Given
        val dice = ScriptedDice(listOf(7, 20))
        val expected = D20Read(natural = 7, rolls = listOf(7), facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.None, rerollOnes = false, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage and disadvantage cancel and one die is rolled`() {
        // Given
        val edge = Edge.of(advantage = true, disadvantage = true)
        val dice = ScriptedDice(listOf(7, 20))
        val expected = D20Read(natural = 7, rolls = listOf(7), facesLeft = listOf(20))

        // When
        val actual = dice.d20(edge, rerollOnes = false, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage and disadvantage cancel even with a third die`() {
        // Given
        val edge = Edge.of(advantage = true, disadvantage = true)
        val dice = ScriptedDice(listOf(7, 20, 3))
        val expected = D20Read(natural = 7, rolls = listOf(7), facesLeft = listOf(20, 3))

        // When
        val actual = dice.d20(edge, rerollOnes = false, thirdDie = true).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage rolls two dice and the higher counts`() {
        // Given
        val dice = ScriptedDice(listOf(7, 20, 3))
        val expected = D20Read(natural = 20, rolls = listOf(7, 20), facesLeft = listOf(3))

        // When
        val actual = dice.d20(Edge.Advantage, rerollOnes = false, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage counts the higher die when it falls first`() {
        // Given
        val dice = ScriptedDice(listOf(20, 7, 3))
        val expected = D20Read(natural = 20, rolls = listOf(20, 7), facesLeft = listOf(3))

        // When
        val actual = dice.d20(Edge.Advantage, rerollOnes = false, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disadvantage rolls two dice and the lower counts`() {
        // Given
        val dice = ScriptedDice(listOf(7, 20, 3))
        val expected = D20Read(natural = 7, rolls = listOf(7, 20), facesLeft = listOf(3))

        // When
        val actual = dice.d20(Edge.Disadvantage, rerollOnes = false, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disadvantage counts the lower die when it falls second`() {
        // Given
        val dice = ScriptedDice(listOf(20, 7, 3))
        val expected = D20Read(natural = 7, rolls = listOf(20, 7), facesLeft = listOf(3))

        // When
        val actual = dice.d20(Edge.Disadvantage, rerollOnes = false, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a third die advantage rolls three and the highest counts wherever it falls`() {
        // Given
        val table = listOf(
            listOf(7, 3, 20, 9) to D20Read(natural = 20, rolls = listOf(7, 3, 20), facesLeft = listOf(9)),
            listOf(7, 20, 3, 9) to D20Read(natural = 20, rolls = listOf(7, 20, 3), facesLeft = listOf(9)),
            listOf(20, 7, 3, 9) to D20Read(natural = 20, rolls = listOf(20, 7, 3), facesLeft = listOf(9)),
        )
        val expected = table.map { (_, read) -> read }

        // When
        val actual = table.map { (faces, _) ->
            val dice = ScriptedDice(faces)
            dice.d20(Edge.Advantage, rerollOnes = false, thirdDie = true).readFrom(dice)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three ones with a third die and no rerolling count as a 1`() {
        // Given
        val dice = ScriptedDice(listOf(1, 1, 1, 9))
        val expected = D20Read(natural = 1, rolls = listOf(1, 1, 1), facesLeft = listOf(9))

        // When
        val actual = dice.d20(Edge.Advantage, rerollOnes = false, thirdDie = true).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a third die does nothing for disadvantage`() {
        // Given
        val dice = ScriptedDice(listOf(7, 20, 3, 9))
        val expected = D20Read(natural = 7, rolls = listOf(7, 20), facesLeft = listOf(3, 9))

        // When
        val actual = dice.d20(Edge.Disadvantage, rerollOnes = false, thirdDie = true).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a third die does nothing for a plain roll`() {
        // Given
        val dice = ScriptedDice(listOf(7, 20, 3, 9))
        val expected = D20Read(natural = 7, rolls = listOf(7), facesLeft = listOf(20, 3, 9))

        // When
        val actual = dice.d20(Edge.None, rerollOnes = false, thirdDie = true).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 1 stands when ones are not rolled again`() {
        // Given
        val dice = ScriptedDice(listOf(1, 20))
        val expected = D20Read(natural = 1, rolls = listOf(1), facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.None, rerollOnes = false, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 1 is rolled again at once and the new roll stands`() {
        // Given
        val dice = ScriptedDice(listOf(1, 20))
        val expected = D20Read(natural = 20, rolls = listOf(20), facesLeft = emptyList())

        // When
        val actual = dice.d20(Edge.None, rerollOnes = true, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 1 rolled again that comes up 1 stands`() {
        // Given
        val dice = ScriptedDice(listOf(1, 1, 20))
        val expected = D20Read(natural = 1, rolls = listOf(1), facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.None, rerollOnes = true, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 2 is not rolled again`() {
        // Given
        val dice = ScriptedDice(listOf(2, 20))
        val expected = D20Read(natural = 2, rolls = listOf(2), facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.None, rerollOnes = true, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with advantage each die that comes up 1 is rolled again before the next die`() {
        // Given
        val dice = ScriptedDice(listOf(1, 5, 1, 9, 20))
        val expected = D20Read(natural = 9, rolls = listOf(5, 9), facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.Advantage, rerollOnes = true, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with advantage a second die rolled again to another 1 stands`() {
        // Given
        val dice = ScriptedDice(listOf(5, 1, 1, 20))
        val expected = D20Read(natural = 5, rolls = listOf(5, 1), facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.Advantage, rerollOnes = true, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage each die that comes up 1 is rolled again and the lower new roll counts`() {
        // Given
        val dice = ScriptedDice(listOf(1, 5, 1, 9, 20))
        val expected = D20Read(natural = 5, rolls = listOf(5, 9), facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.Disadvantage, rerollOnes = true, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage two dice rolled again to ones count as a 1`() {
        // Given
        val dice = ScriptedDice(listOf(1, 1, 1, 1, 20))
        val expected = D20Read(natural = 1, rolls = listOf(1, 1), facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.Disadvantage, rerollOnes = true, thirdDie = false).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a third die each of the three is rolled again on a 1`() {
        // Given
        val dice = ScriptedDice(listOf(1, 5, 1, 9, 1, 1, 20))
        val expected = D20Read(natural = 9, rolls = listOf(5, 9, 1), facesLeft = listOf(20))

        // When
        val actual = dice.d20(Edge.Advantage, rerollOnes = true, thirdDie = true).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cancelled roll rolls its one die again on a 1 and leaves the rest`() {
        // Given
        val edge = Edge.of(advantage = true, disadvantage = true)
        val dice = ScriptedDice(listOf(1, 5, 1, 9))
        val expected = D20Read(natural = 5, rolls = listOf(5), facesLeft = listOf(1, 9))

        // When
        val actual = dice.d20(edge, rerollOnes = true, thirdDie = true).readFrom(dice)

        // Then
        assertEquals(expected, actual)
    }
}
