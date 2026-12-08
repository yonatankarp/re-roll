package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The rounds begun since anyone last took damage, which end a fight as a stand-off at ten.

private val PLAYER = ActorId.PLAYER

private fun DndState.calm() = combat?.calmRounds

class CalmRoundsTest {
    @Test
    fun `a round begun with no one hurt is one more calm round`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(), index = 1, round = 4, calmRounds = 3)
        val expected = 4

        // When
        val actual = fight.after(DndEvent.TurnAdvanced).calm()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn passing within a round adds no calm round`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(), round = 4, calmRounds = 3)
        val expected = 3

        // When
        val actual = fight.after(DndEvent.TurnAdvanced).calm()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage breaks the calm`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(), round = 4, calmRounds = 3)
        val expected = 0

        // When
        val actual = fight.after(damaged(PLAYER, 3)).calm()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage temporary hit points take keeps the calm`() {
        // Given
        val fight = aFight(fighter(PLAYER).copy(tempHp = 5), goblin(), round = 4, calmRounds = 3)
        val expected = 3

        // When
        val actual = fight.after(damaged(PLAYER, 5)).calm()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage past temporary hit points breaks the calm`() {
        // Given
        val fight = aFight(fighter(PLAYER).copy(tempHp = 5), goblin(), round = 4, calmRounds = 3)
        val expected = 0

        // When
        val actual = fight.after(damaged(PLAYER, 6)).calm()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage at all keeps the calm`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(), round = 4, calmRounds = 3)
        val expected = 3

        // When
        val actual = fight.after(damaged(PLAYER, 0)).calm()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's calm rounds are never below none`() {
        // Given
        val expected = "Calm rounds can't be -1"

        // When
        val actual = kotlin.test.assertFailsWith<IllegalArgumentException> {
            aFight(fighter(PLAYER), goblin(), calmRounds = -1)
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
