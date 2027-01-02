package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The face a check's d20 counted as, where a feature raised it, as a save keeps it: read back as it was, written only
// where the die counted as more than it shows, and refused where it does not.

/** The player's check at DC 15 showing a 4 that counted as 10, with 7 added. */
private val A_FOUR_COUNTING_AS_TEN = DndEvent.RollReported(
    ActorId.PLAYER, D20Face.of(4), 17, DndEvent.RollReported.Against.Check(Dc.of(15)), counted = D20Face.of(10),
)

/** That check as a save holds it, its die counting as [counted]. */
private fun theCheckCounting(counted: String) =
    """{"kind":"dnd5.5e:rollReported","actor":"player","natural":4,"total":17,"against":{"is":"check","dc":15},"counted":$counted}"""

private const val THE_EVENT = "save.log.0.events.1"

class CountedSavedTest {
    @Test
    fun `a die that counted as more reads back as it was`() {
        // Given
        val save = aSaveHolding(events = listOf(A_FOUR_COUNTING_AS_TEN))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die that counted as more is written with the face it counted as`() {
        // Given
        val expected = theCheckCounting("10")

        // When
        val actual = theJsonOfTheOneIn(aSaveHolding(events = listOf(A_FOUR_COUNTING_AS_TEN)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die that counted as it shows writes no face it counted as`() {
        // Given
        val expected = false

        // When
        val actual = "counted" in theJsonOfTheOneIn(aSaveHolding(events = listOf(A_FOUR_COUNTING_AS_TEN.copy(counted = null))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die counting as no more than it shows is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_EVENT))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(theCheckCounting("4")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die counting as a face no d20 has is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_EVENT))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(theCheckCounting("21")))

        // Then
        assertEquals(expected, actual)
    }
}
