package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// How long a creature holds its breath coming into a fight underwater: 1 plus its Constitution modifier minutes, at
// least 30 seconds, or its stat block's printed minutes; a minute is 10 rounds. One that breathes water holds none.

private val PLAYER = ActorId.PLAYER

class BreathTest {
    @Test
    fun `a fighter holds its breath ten rounds a minute for 1 plus its constitution modifier and at least 5`() {
        // Given
        val constitutions = listOf(8, 10, 14)
        val expected = listOf(5, 10, 30)

        // When
        val actual = constitutions.map { thePlayerAs(aFighterOfConstitution(it)).breathRounds(WATER_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin of constitution 10 holds its breath ten rounds`() {
        // Given
        val expected = 10

        // When
        val actual = aGoblin().breathRounds(WATER_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin printed holding its breath an hour holds it 600 rounds`() {
        // Given
        val expected = 600

        // When
        val actual = aGoblinMadeUp(BREATH_HOLDING_GOBLIN).breathRounds(WATER_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter of constitution 10 coming into the water in round 3 holds its breath until its turn in round 13`() {
        // Given
        val expected = breathUntil(PLAYER, 13)

        // When
        val actual = thePlayerAs(aFighterOfConstitution(10)).breathHeld(3, WATER_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with gills holds no breath`() {
        // Given
        val expected = null

        // When
        val actual = thePlayerAs(A_GILLED_FIGHTER).breathHeld(1, WATER_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that breathes water holds no breath`() {
        // Given
        val expected = null

        // When
        val actual = aGoblinMadeUp(GILLED_GOBLIN).breathHeld(1, WATER_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
