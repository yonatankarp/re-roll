package com.yonatankarp.reroll.dnd.grid.ground

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A Long Jump is no feet or more, from standing, after a run-up and the run-up itself: a creature with Strength 0
// jumps no feet at all.

private const val REFUSED = "A jump is no feet or more"

class LongJumpTest {
    @Test
    fun `a jump of no feet from standing, running or for the run-up is a jump`() {
        // Given
        val expected = true

        // When
        val actual = runCatching { LongJump(standing = 0, running = 0, runUp = 0) }.isSuccess

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a standing jump of less than no feet is refused`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> { LongJump(standing = -1, running = 10, runUp = 10) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a running jump of less than no feet is refused`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> { LongJump(standing = 5, running = -1, runUp = 10) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run-up of less than no feet is refused`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> { LongJump(standing = 5, running = 10, runUp = -1) }.message

        // Then
        assertEquals(expected, actual)
    }
}
