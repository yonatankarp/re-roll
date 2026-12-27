package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Answering where Sleep is aimed: only a square offered is cast at; anything else is the kernel's Refusal, never a
// failure to read the answer as a column and row.

/** The wizard aiming Sleep, with 5,4 the one square in range. */
private val AIMING_SLEEP_AT_ONE_SQUARE = AimArea(ActorId.PLAYER, SLEEP.id, null, listOf(AimArea.Aim(Square(5, 4), emptyList())))

class AimAreaTest {
    @Test
    fun `the square offered is cast at`() {
        // Given
        val expected = DndFrame.CastInArea(ActorId.PLAYER, SLEEP.id, null, Square(5, 4))

        // When
        val actual = AIMING_SLEEP_AT_ONE_SQUARE.answered(Option.Id("5,4"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that is no column and row is refused`() {
        // Given
        val expected = "Not a square to aim at now: over-there"

        // When
        val actual = assertFailsWith<Refusal> { AIMING_SLEEP_AT_ONE_SQUARE.answered(Option.Id("over-there")) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square out of range is refused`() {
        // Given
        val expected = "Not a square to aim at now: 9,9"

        // When
        val actual = assertFailsWith<Refusal> { AIMING_SLEEP_AT_ONE_SQUARE.answered(Option.Id("9,9")) }.message

        // Then
        assertEquals(expected, actual)
    }
}
