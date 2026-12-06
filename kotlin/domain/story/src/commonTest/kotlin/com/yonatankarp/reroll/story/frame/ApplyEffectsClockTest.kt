package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.setFlag
import kotlin.test.Test
import kotlin.test.assertEquals

// What the manor's dread sets off at 2: two thresholds stand there, the first writing its goto first.
private val AT_TWO = listOf(setFlag("two"), adjustResource("oil", -1), goto("attic"))

// What dusk sets off at 1, its only step: the same flag twice, then the food.
private val AT_DUSK = listOf(setFlag("dim"), setFlag("dim"), adjustResource("food", -1))

// A clock advanced at the manor. Dread stops at 5 and lists its thresholds as 4 (late), 2 (to the attic, two), 2 (oil)
// and 5 (the tide moves on); the tide stops at 3, with thresholds at 1 (wet) and 3 (to the cellar); dusk stops at 1.
// The busy story has dread at 2.
class ApplyEffectsClockTest {
    @Test
    fun `a clock moves on by what the effect says from where the story has it`() {
        // Given
        val expected = mapOf(
            (advance("dread", 1) to "fresh") to happened(clockAdvanced("dread", 1)),
            (advance("dread", 1) to "busy") to happened(clockAdvanced("dread", 3)),
            (advance("tide", 1) to "tide 1") to happened(clockAdvanced("tide", 2)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clock at its last step stays there and sets nothing off`() {
        // Given
        val expected = mapOf(
            (advance("dread", 1) to "dread 5") to happened(clockAdvanced("dread", 5)),
            (advance("dusk", 1) to "dusk 1") to happened(clockAdvanced("dusk", 1)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clock that comes to a step sets off every threshold there in the order listed with the goto last`() {
        // Given
        val expected = happened(clockAdvanced("dread", 2)) leaving AT_TWO

        // When
        val actual = atTheManor("fresh", advance("dread", 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clock that passes a step sets off the thresholds there`() {
        // Given
        val expected = happened(clockAdvanced("dread", 3)) leaving AT_TWO

        // When
        val actual = atTheManor("fresh", advance("dread", 3))

        // Then
        assertEquals(expected, actual)
    }

    // From 2 the thresholds at 2 are behind it.
    @Test
    fun `a clock sets off only the thresholds past where it stood`() {
        // Given
        val late = setFlag("late")
        val expected = mapOf(
            advance("dread", 2) to (happened(clockAdvanced("dread", 4)) leaving listOf(late)),
            advance("dread", 3) to (happened(clockAdvanced("dread", 5)) leaving listOf(late, advance("tide"))),
            advance("dread", 9) to (happened(clockAdvanced("dread", 5)) leaving listOf(late, advance("tide"))),
        )

        // When
        val actual = expected.keys.associateWith { atTheManor("busy", it) }

        // Then
        assertEquals(expected, actual)
    }

    // Dread lists its threshold at 4 before those at 2, and that is the order they are set off in.
    @Test
    fun `a clock moved past its last step stops there and sets off every threshold on the way as listed`() {
        // Given
        val expected = happened(clockAdvanced("dread", 5)) leaving
            listOf(setFlag("late"), setFlag("two"), adjustResource("oil", -1), advance("tide"), goto("attic"))

        // When
        val actual = atTheManor("fresh", advance("dread", 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clock stopped short at its last step sets off the thresholds there`() {
        // Given
        val expected = mapOf(
            (advance("dread", 1) to "dread 4") to (happened(clockAdvanced("dread", 5)) leaving listOf(advance("tide"))),
            (advance("dread", 2) to "dread 4") to (happened(clockAdvanced("dread", 5)) leaving listOf(advance("tide"))),
            (advance("dusk", 2) to "fresh") to (happened(clockAdvanced("dusk", 1)) leaving AT_DUSK),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a threshold sets off each thing it lists as often as it lists it`() {
        // Given
        val expected = happened(clockAdvanced("dusk", 1)) leaving AT_DUSK

        // When
        val actual = atTheManor("fresh", advance("dusk", 1))

        // Then
        assertEquals(expected, actual)
    }

    // The tide's first threshold and its last, each alone and both at once.
    @Test
    fun `each threshold is set off as the clock comes to it`() {
        // Given
        val wet = setFlag("wet")
        val expected = mapOf(
            (advance("tide", 1) to "fresh") to (happened(clockAdvanced("tide", 1)) leaving listOf(wet)),
            (advance("tide", 1) to "tide 2") to (happened(clockAdvanced("tide", 3)) leaving listOf(goto("cellar"))),
            (advance("tide", 2) to "tide 1") to (happened(clockAdvanced("tide", 3)) leaving listOf(goto("cellar"))),
            (advance("tide", 3) to "fresh") to (happened(clockAdvanced("tide", 3)) leaving listOf(wet, goto("cellar"))),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a threshold sets off waits behind what was still to happen`() {
        // Given
        val after = setFlag("after")
        val expected = happened(clockAdvanced("dread", 2)) leaving listOf(after) + AT_TWO

        // When
        val actual = atTheManor("fresh", advance("dread", 2), after)

        // Then
        assertEquals(expected, actual)
    }
}
