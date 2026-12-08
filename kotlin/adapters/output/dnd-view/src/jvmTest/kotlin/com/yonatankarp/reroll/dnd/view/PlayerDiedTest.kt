package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.dnd.system.aNewRun
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Whether Hollis Brand is dead, for the title of a defeat.

class PlayerDiedTest {
    @Test
    fun `the hero whole is alive`() {
        // Given
        val run = HOLLIS_CHOSEN

        // When
        val actual = THE_VIEW.playerDied(run)

        // Then
        assertFalse(actual)
    }

    @Test
    fun `the hero dying is not yet dead`() {
        // Given
        val run = HOLLIS_CHOSEN.withHollis(hp = 0)

        // When
        val actual = THE_VIEW.playerDied(run)

        // Then
        assertFalse(actual)
    }

    @Test
    fun `the hero with three failed death saving throws is dead`() {
        // Given
        val run = HOLLIS_CHOSEN.withHollis(hp = 0, failures = 3)

        // When
        val actual = THE_VIEW.playerDied(run)

        // Then
        assertTrue(actual)
    }

    @Test
    fun `the hero at six levels of exhaustion is dead`() {
        // Given
        val run = HOLLIS_CHOSEN.withHollis(exhaustion = 6)

        // When
        val actual = THE_VIEW.playerDied(run)

        // Then
        assertTrue(actual)
    }

    @Test
    fun `a run with no hero yet has no dead hero`() {
        // Given
        val run = aNewRun()

        // When
        val actual = THE_VIEW.playerDied(run)

        // Then
        assertFalse(actual)
    }
}
