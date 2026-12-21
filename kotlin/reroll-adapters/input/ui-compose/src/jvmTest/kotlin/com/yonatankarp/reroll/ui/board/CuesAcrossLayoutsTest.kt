package com.yonatankarp.reroll.ui.board

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_ANSWER_TAKEN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkFrom
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The shortbow's shot that ends the fight on the road, recorded from u8a: the roll (900ms), the chief's wound (650ms),
// his fall (700ms) and Victory (1300ms). The window narrows to a phone's while the wound plays, which draws the board
// again in the phone's layout.
@OptIn(ExperimentalTestApi::class)
class CuesAcrossLayoutsTest {
    private val theShot = RecordedView.of("combat-won").cues
    private val theEnd = theOldRoadOn(Page.of(aWalkFrom("combat-round-two", "combat-won").walkedTo(THE_ANSWER_TAKEN)))
        .copy(cues = theShot, held = RecordedView.of("combat-round-two").combat)

    @Test
    fun `a board drawn again as the window narrows goes on from the cue playing, never from the first`() = inADesktopWindow {
        // Given
        var screen by mutableStateOf(theEnd)
        var width by mutableStateOf(WidthClass.Desktop)
        val begun = mutableListOf<Int>()
        mainClock.autoAdvance = false
        setContent {
            aPlay(screen, width, onBeginCue = { place ->
                begun += place
                screen = screen.copy(playing = place)
            })
        }
        val expected = listOf(0, 1, 1, 2, 3)

        // When
        mainClock.advanceTimeBy(INTO_THE_WOUND)
        width = WidthClass.Phone
        mainClock.advanceTimeBy(TO_THE_END)
        val actual = begun.toList()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** Past the roll's 900ms, into the wound's 650ms. */
        const val INTO_THE_WOUND = 1_100L

        /** Longer than every cue together. */
        const val TO_THE_END = 5_000L
    }
}
