package com.yonatankarp.reroll.ui.dice

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.fixtures.A_CRITICAL_DAGGER
import com.yonatankarp.reroll.ui.fixtures.ORENS_SHOT
import com.yonatankarp.reroll.ui.fixtures.THE_CHIEFS_SWING
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGERS_DAMAGE
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.THE_THROW_TAKEN
import com.yonatankarp.reroll.ui.fixtures.aDaggerThrown
import com.yonatankarp.reroll.ui.fixtures.aThrowInTheFight
import kotlin.test.Test
import kotlin.test.assertEquals

// Which rolls are thrown on the table as dice between two sessions of a run.
class ThrownTest {
    @Test
    fun `the player's own d20s rolled since are thrown in the order rolled`() {
        // Given
        val turn = aThrowInTheFight(listOf(THE_DAGGER_THROWN, THE_DAGGERS_DAMAGE, ORENS_SHOT, THE_CHIEFS_SWING, A_CRITICAL_DAGGER))
        val expected = listOf(THE_DAGGER_THROWN, A_CRITICAL_DAGGER)

        // When
        val actual = thrownBetween(turn, turn.walkedTo(THE_THROW_TAKEN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rolls of the last answer are not thrown again while no answer is given`() {
        // Given
        val thrown = aThrowInTheFight(listOf(THE_DAGGER_THROWN)).walkedTo(THE_THROW_TAKEN)
        val expected = emptyList<Roll>()

        // When
        val actual = thrownBetween(thrown, thrown)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll of the player's whose die that counted is no d20 is not thrown`() {
        // Given
        val turn = aThrowInTheFight(listOf(THE_DAGGER_THROWN.copy(kept = Roll.Kept(6, 4))))
        val expected = emptyList<Roll>()

        // When
        val actual = thrownBetween(turn, turn.walkedTo(THE_THROW_TAKEN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is thrown where there was no run before`() {
        // Given
        val thrown = aThrowInTheFight(listOf(aDaggerThrown(13, "13 + 6 = 19 vs AC 17", Roll.Outcome.Hit))).walkedTo(THE_THROW_TAKEN)
        val expected = emptyList<Roll>()

        // When
        val actual = thrownBetween(null, thrown)

        // Then
        assertEquals(expected, actual)
    }
}
