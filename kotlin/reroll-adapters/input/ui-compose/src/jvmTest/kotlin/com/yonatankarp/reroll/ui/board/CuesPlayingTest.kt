package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road recorded from u8a, on a board of 10 pixels a square: in the first round Tobin walks from 5,5 up
// beside the road to 9,6; in the second he swings his battleaxe at the chief on 10,7, the square below and right of his;
// before it the wizard threw a dagger at the chief. Where each token stands off its square as the cue playing moves it.
class CuesPlayingTest {
    private val view = Framing.View(10f, Offset.Zero)
    private val tobinsWalk = RecordedView.of("combat-first-round").cues.filterIsInstance<Cue.Moved>().single { it.fighter == TOBIN }
    private val roundTwo = RecordedView.of("combat-round-two")
    private val tobinsBlow = roundTwo.cues.filterIsInstance<Cue.Rolled>().single { it.by == TOBIN }
    private val theDagger = RecordedView.of("combat-struck").cues.filterIsInstance<Cue.Rolled>().single()
    private val struck = RecordedView.of("combat-struck").combat.fighters

    private suspend fun playing(cue: Cue, shown: Float) = CuesPlaying(listOf(cue), 0).also { it.shown.snapTo(shown) }

    @Test
    fun `halfway through his walk tobin stands on its middle square`() = runTest {
        // Given
        val play = playing(tobinsWalk, HALFWAY)
        val expected = Offset(-20f, -20f)

        // When
        val actual = play.shiftOf(TOBIN, TOBINS_SQUARE, struck, view, still = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with less motion tobin stands at once on the square he walks to`() = runTest {
        // Given
        val play = playing(tobinsWalk, BEGUN)
        val expected = Offset.Zero

        // When
        val actual = play.shiftOf(TOBIN, TOBINS_SQUARE, struck, view, still = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the others stand still while tobin walks`() = runTest {
        // Given
        val play = playing(tobinsWalk, HALFWAY)
        val expected = Offset.Zero

        // When
        val actual = play.shiftOf(THE_CHIEF, THE_CHIEFS_SQUARE, struck, view, still = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the height of his lunge tobin is nearly halfway to the chief`() = runTest {
        // Given
        val play = playing(tobinsBlow, HEIGHT_OF_THE_LUNGE)
        val expected = Offset(4.5f, 4.5f)

        // When
        val actual = play.shiftOf(TOBIN, TOBINS_SQUARE, struck, view, still = false).rounded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tobin does not lunge while his die is still tumbling`() = runTest {
        // Given
        val play = playing(tobinsBlow, TUMBLING)
        val expected = Offset.Zero

        // When
        val actual = play.shiftOf(TOBIN, TOBINS_SQUARE, struck, view, still = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with less motion tobin swings without lunging`() = runTest {
        // Given
        val play = playing(tobinsBlow, HEIGHT_OF_THE_LUNGE)
        val expected = Offset.Zero

        // When
        val actual = play.shiftOf(TOBIN, TOBINS_SQUARE, struck, view, still = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger thrown from afar does not lunge`() = runTest {
        // Given
        val play = playing(theDagger, HEIGHT_OF_THE_LUNGE)
        val expected = Offset.Zero

        // When
        val actual = play.shiftOf(ActorId.PLAYER, THE_WIZARDS_SQUARE, struck, view, still = false)

        // Then
        assertEquals(expected, actual)
    }

    private fun Offset.rounded() = Offset(Math.round(x * 100) / 100f, Math.round(y * 100) / 100f)

    private companion object {
        val TOBIN = ActorId("companion-1")
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val TOBINS_SQUARE = Combat.Square(9, 6)
        val THE_CHIEFS_SQUARE = Combat.Square(10, 7)
        val THE_WIZARDS_SQUARE = Combat.Square(5, 4)
        const val BEGUN = 0f
        const val HALFWAY = 0.5f
        const val TUMBLING = 0.3f

        /** Halfway between the die landing, at 55% of the roll, and its end. */
        const val HEIGHT_OF_THE_LUNGE = 0.775f
    }
}
