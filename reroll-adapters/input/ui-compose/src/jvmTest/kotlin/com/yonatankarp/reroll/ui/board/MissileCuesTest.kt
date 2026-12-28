package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithTag
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.ui.dice.readOut
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road recorded from u8a, as it stood when the wizard threw a dagger at the Goblin Chief, with one
// attack played alone over it: the dagger, Bram's Guiding Bolt and Tobin's battleaxe blow from the second round.
@OptIn(ExperimentalTestApi::class)
class MissileCuesTest {
    private val roundTwo = RecordedView.of("combat-round-two").cues
    private val theDagger = RecordedView.of("combat-struck").cues.filterIsInstance<Cue.Rolled>().single()
    private val bramsBolt = roundTwo.filterIsInstance<Cue.Rolled>().single { it.attack?.name == "Guiding Bolt" }
    private val tobinsBlow = roundTwo.filterIsInstance<Cue.Rolled>().single { it.attack?.name == "Battleaxe" }
    private val readOut = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and
        SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    private fun ComposeUiTest.playing(cue: Cue, still: Boolean = false) {
        mainClock.autoAdvance = false
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-struck"))).copy(cues = listOf(cue)), still = still) }
    }

    private fun ComposeUiTest.missiles(): Int = onAllNodesWithTag(MISSILE).fetchSemanticsNodes().size

    @Test
    fun `the dagger flies to the chief once its die has landed`() = inADesktopWindow {
        // Given
        playing(theDagger)
        val expected = 0 to 1

        // When
        mainClock.advanceTimeBy(TUMBLING)
        val tumbling = missiles()
        mainClock.advanceTimeBy(INTO_THE_ARROWS_FLIGHT - TUMBLING)
        val actual = tumbling to missiles()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bram's guiding bolt streaks to the chief late in its roll`() = inADesktopWindow {
        // Given
        playing(bramsBolt)
        val expected = 1

        // When
        mainClock.advanceTimeBy(INTO_THE_BOLTS_FLIGHT)
        val actual = missiles()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tobin's battleaxe blow flies nothing`() = inADesktopWindow {
        // Given
        playing(tobinsBlow)
        val expected = 0

        // When
        mainClock.advanceTimeBy(INTO_THE_ARROWS_FLIGHT)
        val actual = missiles()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with less motion nothing flies`() = inADesktopWindow {
        // Given
        playing(theDagger, still = true)
        val expected = 0

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = missiles()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a screen reader reads only the roll while the dagger flies`() = inADesktopWindow {
        // Given
        playing(theDagger)
        val expected = listOf(listOf(theDagger.roll.readOut)) to false

        // When
        mainClock.advanceTimeBy(INTO_THE_ARROWS_FLIGHT)
        val said = onAllNodes(readOut).fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription] }
        val missileSays = onAllNodesWithTag(MISSILE).fetchSemanticsNodes().single().config.contains(SemanticsProperties.ContentDescription)
        val actual = said to missileSays

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** While the die tumbles, before 495ms. */
        const val TUMBLING = 300L

        /** Within the arrow's flight, from 495ms to 795ms. */
        const val INTO_THE_ARROWS_FLIGHT = 650L

        /** Within the bolt's flight, from 495ms to the roll's end at 900ms. */
        const val INTO_THE_BOLTS_FLIGHT = 850L

        const val A_MOMENT = 100L
    }
}
