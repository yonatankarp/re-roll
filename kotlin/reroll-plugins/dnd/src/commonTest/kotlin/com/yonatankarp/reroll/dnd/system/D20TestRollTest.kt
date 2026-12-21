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
private fun testing(roller: Actor, edge: Edge, bonus: Int, adds: RollBonus.Roll?, vararg faces: Int): TestMade {
    val dice = ScriptedDice(faces.toList())
    return TestMade(roller.rollD20Test(edge, bonus, adds, dice), dice.left)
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
    fun `with advantage the higher of two d20s counts`() {
        // Given
        val expected = TestMade(D20Test(face(9), 12), emptyList())

        // When
        val actual = testing(aGoblin(), Edge.Advantage, 3, null, 4, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage the lower of two d20s counts`() {
        // Given
        val expected = TestMade(D20Test(face(4), 7), emptyList())

        // When
        val actual = testing(aGoblin(), Edge.Disadvantage, 3, null, 4, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed save rolls the d4 after the d20`() {
        // Given
        val expected = TestMade(D20Test(face(12), 15), emptyList())

        // When
        val actual = testing(A_BLESSED_GOBLIN, Edge.None, 0, RollBonus.Roll.SavingThrows, 12, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed save with advantage rolls the d4 after both d20s`() {
        // Given
        val expected = TestMade(D20Test(face(9), 11), emptyList())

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
}
