package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// When a sensible barbarian attacks recklessly: where Advantage adds more to its Strength attack than the blows it
// opens itself to would cost. The level 2 barbarian, its Bonus Action spent so that Rage is not what it weighs.

private val DECIDING = Option.Id(RECKLESS_OPTION)

private val SWINGING = swinging("longsword", GOBLIN)

private val A_BARBARIAN_TO_SWING = aRecklessBarbarian(budget = BONUS_ACTION_SPENT)

class RecklessPolicyTest {
    @Test
    fun `a healthy barbarian beside one goblin attacks recklessly`() {
        // Given
        val expected = DECIDING

        // When
        val actual = aGoblinBesideTheRecklessBarbarian(A_BARBARIAN_TO_SWING).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that decided swings its longsword`() {
        // Given
        val decided = aRecklessBarbarian(RECKLESS, budget = BONUS_ACTION_SPENT)
        val expected = SWINGING

        // When
        val actual = aGoblinBesideTheRecklessBarbarian(decided).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian one blow from falling among four goblins does not`() {
        // Given
        val surrounded = anArena(
            A_BARBARIAN_TO_SWING.copy(hp = 3) to Square(5, 5), aGoblin(hp = 30) to Square(5, 4),
            aGoblin(goblinNumbered(2)) to Square(4, 5), aGoblin(goblinNumbered(3)) to Square(6, 5),
            aGoblin(goblinNumbered(4)) to Square(5, 6),
        )
        val expected = DECIDING

        // When
        val actual = surrounded.partyAnswer()

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `it is worth nothing with no foe in reach of a strength attack`() {
        // Given
        val outOfReach: DndState = anArena(A_BARBARIAN_TO_SWING to Square(5, 5), anArcherGoblinFarAway())
        val expected = DECIDING

        // When
        val actual = outOfReach.partyAnswer()

        // Then
        assertNotEquals(expected, actual)
    }
}

/** A goblin out of the longsword's reach and within the shortbow's. */
private fun anArcherGoblinFarAway() = aGoblin(hp = 30) to Square(5, 25)
