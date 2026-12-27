package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A D20 Test, the order every attack roll, saving throw, ability check and Initiative roll is made in: the d20 with its
// edge, the bonus, then the dice effects add to that kind of roll. A goblin warrior, blessed by the player or not, on
// the faces given.

private val A_BLESSED_GOBLIN = aGoblin(effects = blessedBy(ActorId.PLAYER))

/** The test made, and the faces the dice had left after it. */
private data class TestMade(val test: D20Test, val left: List<Int>)

/** [roller]'s D20 Test with [edge] and [bonus], adding effects' dice to rolls of the kind [adds], on [faces]. */
private fun testing(roller: Actor, edge: Edge, bonus: Int, adds: RollBonus.Roll?, vararg faces: Int): TestMade =
    testingAgain(roller, edge, bonus, adds, null, *faces)

/** [roller]'s D20 Test as [testing] makes it, rolled [again] when that is given. */
private fun testingAgain(roller: Actor, edge: Edge, bonus: Int, adds: RollBonus.Roll?, again: D20Test.Again?, vararg faces: Int): TestMade {
    val dice = ScriptedDice(faces.toList())
    return TestMade(roller.rollD20Test(edge, bonus, adds, dice, again), dice.left)
}

class D20TestRollTest {
    @Test
    fun `with no edge one d20 is rolled and the bonus added`() {
        // Given
        val expected = TestMade(D20Test(face(11), 14), emptyList())

        // When
        val actual = testing(aGoblin(), Edge.None, 3, null, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 stands without a second d20`() {
        // Given
        val expected = TestMade(D20Test(face(1), 4), listOf(15))

        // When
        val actual = testing(aGoblin(), Edge.None, 3, null, 1, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with advantage the higher of two d20s counts, and is kept, the lower set aside`() {
        // Given
        val expected = TestMade(D20Test(face(9), 12, kept = face(9), setAside = face(4)), emptyList())

        // When
        val actual = testing(aGoblin(), Edge.Advantage, 3, null, 4, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage the lower of two d20s counts, the higher kept and set aside`() {
        // Given
        val expected = TestMade(D20Test(face(4), 7, kept = face(9), setAside = face(9)), emptyList())

        // When
        val actual = testing(aGoblin(), Edge.Disadvantage, 3, null, 4, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed save rolls the d4 after the d20`() {
        // Given
        val expected = TestMade(D20Test(face(12), 15, added = 3), emptyList())

        // When
        val actual = testing(A_BLESSED_GOBLIN, Edge.None, 0, RollBonus.Roll.SavingThrows, 12, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed save with advantage rolls the d4 after both d20s`() {
        // Given
        val expected = TestMade(D20Test(face(9), 11, kept = face(9), added = 2, setAside = face(4)), emptyList())

        // When
        val actual = testing(A_BLESSED_GOBLIN, Edge.Advantage, 0, RollBonus.Roll.SavingThrows, 4, 9, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll no effect adds to rolls nothing after the d20 even for the blessed`() {
        // Given
        val expected = TestMade(D20Test(face(12), 12), listOf(3))

        // When
        val actual = testing(A_BLESSED_GOBLIN, Edge.None, 0, null, 12, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolled again with advantage, one d20 is rolled and the higher of it and the kept die counts`() {
        // Given: the kept 9 beats the fresh 5
        val expected = TestMade(D20Test(face(9), 12, kept = face(9), setAside = face(5)), listOf(17))

        // When
        val actual = testingAgain(aGoblin(), Edge.Advantage, 3, null, D20Test.Again(face(9), 0), 5, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolled again with advantage, a fresh d20 higher than the kept one counts`() {
        // Given
        val expected = TestMade(D20Test(face(16), 19, kept = face(16), setAside = face(9)), emptyList())

        // When
        val actual = testingAgain(aGoblin(), Edge.Advantage, 3, null, D20Test.Again(face(9), 0), 16)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolled again with disadvantage, one d20 is rolled and the lower of it and the kept die counts`() {
        // Given: the fresh 18 is held down by the kept 9
        val expected = TestMade(D20Test(face(9), 12, kept = face(18), setAside = face(18)), listOf(2))

        // When
        val actual = testingAgain(aGoblin(), Edge.Disadvantage, 3, null, D20Test.Again(face(9), 0), 18, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolled again with disadvantage, a fresh d20 lower than the kept one counts`() {
        // Given
        val expected = TestMade(D20Test(face(6), 9, kept = face(9), setAside = face(9)), emptyList())

        // When
        val actual = testingAgain(aGoblin(), Edge.Disadvantage, 3, null, D20Test.Again(face(9), 0), 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolled again with no edge, its one d20 is rolled again`() {
        // Given
        val expected = TestMade(D20Test(face(13), 16), listOf(1))

        // When
        val actual = testingAgain(aGoblin(), Edge.None, 3, null, D20Test.Again(null, 0), 13, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolled again, a blessed roll adds what its d4 added before and rolls no d4`() {
        // Given
        val expected = TestMade(D20Test(face(12), 14, added = 2), listOf(4))

        // When
        val actual = testingAgain(A_BLESSED_GOBLIN, Edge.None, 0, RollBonus.Roll.AttackRolls, D20Test.Again(null, 2), 12, 4)

        // Then
        assertEquals(expected, actual)
    }
}
