package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A scene's check waits on the choice of character, which comes first, so a check before it is a fault.

class CheckBeforeChoosingTest {
    @Test
    fun `a check before the player has a character is a fault`() {
        // Given
        val run = aNewRun()
        val expected = "The player has no character yet"

        // When
        val actual = assertFailsWith<IllegalStateException> {
            THE_RULES.resolveCheck(PERCEPTION_TO_SPOT_THE_AMBUSH, run, noDice())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check in a run with no player is a fault`() {
        // Given
        val nobody = DndState(emptyList())
        val expected = "There is no player in the run"

        // When
        val actual = assertFailsWith<IllegalStateException> {
            THE_RULES.resolveCheck(PERCEPTION_TO_SPOT_THE_AMBUSH, nobody, noDice())
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
