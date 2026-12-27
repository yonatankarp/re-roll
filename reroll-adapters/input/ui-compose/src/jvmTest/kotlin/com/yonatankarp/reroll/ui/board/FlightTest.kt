package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import kotlinx.coroutines.test.runTest
import kotlin.math.atan2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The fight on the road recorded from u8a, on a board of 10 pixels a square, as it stood when the wizard on 5,4 threw a
// dagger at the chief on 10,7 (middles 55,45 and 105,75); in the second round Bram, on 5,6, casts Guiding Bolt at the
// chief, and Tobin swings his battleaxe at him. Where the missile of the cue playing flies.
class FlightTest {
    private val view = Framing.View(10f, Offset.Zero)
    private val roundTwo = RecordedView.of("combat-round-two")
    private val theDagger = RecordedView.of("combat-struck").cues.filterIsInstance<Cue.Rolled>().single()
    private val bramsBolt = roundTwo.cues.filterIsInstance<Cue.Rolled>().single { it.attack?.name == "Guiding Bolt" }
    private val tobinsBlow = roundTwo.cues.filterIsInstance<Cue.Rolled>().single { it.attack?.name == "Battleaxe" }
    private val struck = RecordedView.of("combat-struck").combat.fighters

    private suspend fun flight(cue: Cue, shown: Float, still: Boolean = false) =
        CuesPlaying(listOf(cue), 0).also { it.shown.snapTo(shown) }.flightOf(struck, view, still)

    @Test
    fun `the dagger is loosed from the wizard's middle as its die lands, pointing at the chief`() = runTest {
        // Given
        val expected = CuesPlaying.Flight(Cue.Rolled.Attack.Style.Ranged, THE_WIZARDS_MIDDLE, atan2(30f, 50f))

        // When
        val actual = flight(theDagger, LANDED_SHARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dagger reaches the chief's middle a third of the roll after its die lands`() = runTest {
        // Given
        val expected = THE_CHIEFS_MIDDLE

        // When
        val actual = flight(theDagger, LANDED_SHARE + 1f / 3f)?.at?.rounded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `halfway through its flight the dagger has flown less than half the way, speeding up`() = runTest {
        // Given
        val halfway = (THE_WIZARDS_MIDDLE + THE_CHIEFS_MIDDLE) / 2f

        // When
        val actual = flight(theDagger, LANDED_SHARE + 1f / 6f)!!.at

        // Then
        assertTrue(actual.x > THE_WIZARDS_MIDDLE.x && actual.x < halfway.x, "at $actual")
    }

    @Test
    fun `nothing flies while the die tumbles, nor once the dagger has landed`() = runTest {
        // Given
        val expected = listOf(null, null)

        // When
        val actual = listOf(flight(theDagger, TUMBLING), flight(theDagger, LANDED_SHARE + 0.34f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bram's guiding bolt still streaks to the chief near the roll's end and reaches him at its end`() = runTest {
        // Given
        val expected = listOf(Cue.Rolled.Attack.Style.Spell, Cue.Rolled.Attack.Style.Spell) to THE_CHIEFS_MIDDLE

        // When
        val near = flight(bramsBolt, NEAR_THE_END)
        val end = flight(bramsBolt, 1f)
        val actual = listOf(near?.style, end?.style) to end?.at?.rounded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a battleaxe blow within reach flies nothing`() = runTest {
        // Given
        val expected = null

        // When
        val actual = flight(tobinsBlow, NEAR_THE_END)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with less motion nothing flies`() = runTest {
        // Given
        val expected = listOf(null, null)

        // When
        val actual = listOf(flight(theDagger, LANDED_SHARE + 0.1f, still = true), flight(bramsBolt, NEAR_THE_END, still = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shot at no one on the board flies nothing`() = runTest {
        // Given
        val expected = null

        // When
        val actual = flight(theDagger.copy(at = null), LANDED_SHARE + 0.1f)

        // Then
        assertEquals(expected, actual)
    }

    private fun Offset.rounded() = Offset(Math.round(x * 100) / 100f, Math.round(y * 100) / 100f)

    private companion object {
        val THE_WIZARDS_MIDDLE = Offset(55f, 45f)
        val THE_CHIEFS_MIDDLE = Offset(105f, 75f)
        const val TUMBLING = 0.3f
        const val NEAR_THE_END = 0.95f
    }
}
