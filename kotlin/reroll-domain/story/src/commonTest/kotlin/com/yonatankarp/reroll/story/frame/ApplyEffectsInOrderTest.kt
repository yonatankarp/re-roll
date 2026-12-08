package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.clueRevealed
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.flagSet
import com.yonatankarp.reroll.story.fixtures.gainLuck
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.log
import com.yonatankarp.reroll.story.fixtures.luckChanged
import com.yonatankarp.reroll.story.fixtures.resourceAdjusted
import com.yonatankarp.reroll.story.fixtures.reveal
import com.yonatankarp.reroll.story.fixtures.secretRevealed
import com.yonatankarp.reroll.story.fixtures.setFlag
import kotlin.test.Test
import kotlin.test.assertEquals

private val FIRST = setFlag("first")
private val SECOND = setFlag("second")

// Several effects at the manor, played until nothing waits: each frame run and every frame it sets off, each event
// folded into the story before the next frame runs. Dread's thresholds at 2 lead to the attic and take a flask of
// oil, the one at 4 sets a flag and the one at 5 moves the tide on; the tide's at 1 sets a flag and its last, at 3,
// leads to the cellar.
class ApplyEffectsInOrderTest {
    @Test
    fun `a goto lands after everything else wherever it is written`() {
        // Given
        val written = mapOf(
            "first" to arrayOf(goto("attic"), FIRST, SECOND),
            "in the middle" to arrayOf(FIRST, goto("attic"), SECOND),
            "last" to arrayOf(FIRST, SECOND, goto("attic")),
        )
        val landing = log(flagSet("first", true), flagSet("second", true), entered("attic"))
        val expected = mapOf("first" to landing, "in the middle" to landing, "last" to landing)

        // When
        val actual = written.mapValues { (_, effects) -> playedAtTheManor("fresh", *effects) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two gotos only the last lands`() {
        // Given
        val expected = log(flagSet("first", true), flagSet("second", true), entered("attic"))

        // When
        val actual = playedAtTheManor("busy", goto("cellar"), FIRST, goto("attic"), SECOND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gotos with nothing else enter only the last scene`() {
        // Given
        val expected = log(entered("cellar"))

        // When
        val actual = playedAtTheManor("fresh", goto("attic"), goto("cellar"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `effects with no goto among them happen in the order written and enter no scene`() {
        // Given
        val expected = log(flagSet("first", true), resourceAdjusted("oil", 0), flagSet("second", true))

        // When
        val actual = playedAtTheManor("busy", FIRST, adjustResource("oil", -1), SECOND)

        // Then
        assertEquals(expected, actual)
    }

    // The story does not pass through the choice's scene: the cellar is never entered.
    @Test
    fun `the goto of a threshold overrules the one still waiting`() {
        // Given
        val expected =
            log(clockAdvanced("dread", 2), flagSet("two", true), resourceAdjusted("oil", 2), entered("attic"))

        // When
        val actual = playedAtTheManor("fresh", advance("dread", 2), goto("cellar"))

        // Then
        assertEquals(expected, actual)
    }

    // From 2 to 4 dread sets off only its threshold at 4, which leads nowhere.
    @Test
    fun `the goto still waiting lands when the threshold set off has none`() {
        // Given
        val expected = log(clockAdvanced("dread", 4), flagSet("late", true), entered("cellar"))

        // When
        val actual = playedAtTheManor("busy", advance("dread", 2), goto("cellar"))

        // Then
        assertEquals(expected, actual)
    }

    // The oil is spent to nothing and one flask found before the threshold takes one.
    @Test
    fun `what was still to happen happens before what a threshold set off`() {
        // Given
        val expected = log(
            clockAdvanced("dread", 2), flagSet("first", true), resourceAdjusted("oil", 0), resourceAdjusted("oil", 1),
            flagSet("two", true), resourceAdjusted("oil", 0), entered("attic"),
        )

        // When
        val actual = playedAtTheManor(
            "fresh", advance("dread", 2), FIRST, adjustResource("oil", -3), adjustResource("oil", 1),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what was still to happen happens before a threshold that leads nowhere`() {
        // Given
        val expected = log(
            clockAdvanced("dread", 4), flagSet("first", true), resourceAdjusted("oil", 0), resourceAdjusted("oil", 1),
            flagSet("late", true),
        )

        // When
        val actual = playedAtTheManor(
            "busy", advance("dread", 2), FIRST, adjustResource("oil", -3), adjustResource("oil", 1),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a threshold sets off happens when nothing else was still to happen`() {
        // Given
        val expected =
            log(clockAdvanced("dread", 2), flagSet("two", true), resourceAdjusted("oil", 2), entered("attic"))

        // When
        val actual = playedAtTheManor("fresh", advance("dread", 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a threshold that moves another clock sets off that clocks thresholds in turn`() {
        // Given
        val expected = log(
            clockAdvanced("dread", 5), flagSet("first", true), flagSet("late", true), flagSet("two", true),
            resourceAdjusted("oil", 2), clockAdvanced("tide", 1), flagSet("wet", true), entered("attic"),
        )

        // When
        val actual = playedAtTheManor("fresh", advance("dread", 9), FIRST)

        // Then
        assertEquals(expected, actual)
    }

    // The tide stands at 2, so dread's last threshold brings it to its own last, which leads to the cellar.
    @Test
    fun `the goto set off last overrules the one a threshold before it left waiting`() {
        // Given
        val expected = log(
            clockAdvanced("dread", 5), flagSet("first", true), flagSet("late", true), flagSet("two", true),
            resourceAdjusted("oil", 2), clockAdvanced("tide", 3), entered("cellar"),
        )

        // When
        val actual = playedAtTheManor("tide 2", advance("dread", 9), FIRST)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two clocks that each lead somewhere the one moved last decides where`() {
        // Given
        val expectedDreadLast = log(
            clockAdvanced("tide", 3), clockAdvanced("dread", 2), flagSet("wet", true), flagSet("two", true),
            resourceAdjusted("oil", 2), entered("attic"),
        )
        val expectedTideLast = log(
            clockAdvanced("dread", 2), clockAdvanced("tide", 3), flagSet("two", true), resourceAdjusted("oil", 2),
            flagSet("wet", true), entered("cellar"),
        )

        // When
        val actualDreadLast = playedAtTheManor("fresh", advance("tide", 3), advance("dread", 2))
        val actualTideLast = playedAtTheManor("fresh", advance("dread", 2), advance("tide", 3))

        // Then
        assertEquals(expectedDreadLast, actualDreadLast)
        assertEquals(expectedTideLast, actualTideLast)
    }

    @Test
    fun `a clock moved three times sets off each threshold as it comes to it`() {
        // Given
        val expected = log(
            clockAdvanced("tide", 1), clockAdvanced("tide", 2), clockAdvanced("tide", 3), flagSet("wet", true),
            entered("cellar"),
        )

        // When
        val actual = playedAtTheManor("fresh", advance("tide", 1), advance("tide", 1), advance("tide", 1))

        // Then
        assertEquals(expected, actual)
    }

    // From 1 the tide is at its last step after two moves; the third says so again and sets nothing off.
    @Test
    fun `a clock moved on at its last step sets off nothing more`() {
        // Given
        val expected =
            log(clockAdvanced("tide", 2), clockAdvanced("tide", 3), clockAdvanced("tide", 3), entered("cellar"))

        // When
        val actual = playedAtTheManor("tide 1", advance("tide", 1), advance("tide", 1), advance("tide", 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the rule system says happened stands where its effect was written among the storys own`() {
        // Given
        val expected =
            log(luckChanged(2)) + log(flagSet("first", true)) + log(luckChanged(1)) + log(entered("attic"))

        // When
        val actual = playedAtTheManor("fresh", gainLuck(2), FIRST, gainLuck(1), goto("attic"))

        // Then
        assertEquals(expected, actual)
    }

    // Both clues are the ones for the hall, where the story stood before the goto landed.
    @Test
    fun `a secret revealed after a goto is written is still revealed where the story stood`() {
        // Given
        val expected = log(
            secretRevealed("letter"), clueRevealed("letter", "Ash in the grate"), secretRevealed("knock"),
            clueRevealed("knock", "Scratches on the door"), entered("attic"),
        )

        // When
        val actual = playedAtTheManor("busy", reveal("letter"), goto("attic"), reveal("knock"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resource spent past nothing is counted up again from nothing`() {
        // Given
        val expected = log(resourceAdjusted("oil", 0), resourceAdjusted("oil", 2))

        // When
        val actual = playedAtTheManor("busy", adjustResource("oil", -9), adjustResource("oil", 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resource gained and then spent past nothing ends at nothing`() {
        // Given
        val expected = log(resourceAdjusted("oil", 5), resourceAdjusted("oil", 0))

        // When
        val actual = playedAtTheManor("fresh", adjustResource("oil", 2), adjustResource("oil", -9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attitude moved twice is moved the second time from where the first left it`() {
        // Given
        val expected = log(attitudeAdjusted("crow", -2), attitudeAdjusted("crow", 1))

        // When
        val actual = playedAtTheManor("busy", adjustAttitude("crow", -7), adjustAttitude("crow", 3))

        // Then
        assertEquals(expected, actual)
    }
}
