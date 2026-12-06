package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.clock
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

private fun threshold(value: Int) = Clock.Threshold(value, effects(goto("hall")))

private fun clock(max: Int, vararg thresholds: Int) = Clock(clockId("dread"), max, thresholds.map(::threshold))

// Verdicts from the "clock" rows of oracle-story.ts.
class ClockTest {
    // ClockSchema: max is min(1).
    @Test
    fun `a clock has at least one step`() {
        // Given
        val expected = mapOf(
            -1 to "Clock dread needs a max of 1 or more, not -1",
            0 to "Clock dread needs a max of 1 or more, not 0",
            1 to null,
            2 to null,
        )

        // When
        val actual = expected.keys.associateWith { max -> refusal { clock(max) } }

        // Then
        assertEquals(expected, actual)
    }

    // ClockSchema: a threshold's value is min(1). validateAdventure: "4 is above its max", which TypeScript reports
    // as an issue and Kotlin refuses to build.
    @Test
    fun `a threshold is a step the clock can reach`() {
        // Given
        val unreachable = "Clock dread: 4 is above its max"
        val expected = mapOf(
            listOf(-1) to "A clock starts at 0, so it can't reach -1",
            listOf(0) to "A clock starts at 0, so it can't reach 0",
            listOf(1) to null,
            listOf(3) to null,
            listOf(4) to unreachable,
            listOf(4, 1, 2) to unreachable,
            listOf(1, 4, 2) to unreachable,
            listOf(1, 2, 4) to unreachable,
            listOf(1, 2, 3) to null,
            // Neither ordered nor distinct: thresholds may come in any order and two may share a value.
            listOf(3, 3, 1) to null,
        )

        // When
        val actual = expected.keys.associateWith { values -> refusal { clock(3, *values.toIntArray()) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its thresholds when the callers list changes`() {
        // Given
        val expected = threshold(1)
        val thresholds = mutableListOf(expected)
        val clock = Clock(clockId("dread"), 3, thresholds)

        // When
        thresholds.clear()
        thresholds += threshold(2)
        val actual = clock.thresholds.single()

        // Then
        assertSame(expected, actual)
    }
}
