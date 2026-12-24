package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkAsRecorded
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.paper
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test

/**
 * The fight in the unicorn's glade, a test adventure fielding the srd52 unicorn, as the harness recorded it from its
 * seed, all of it that run's own: its adventure's card, its scene and title, its party, story, choices, rolls and fight.
 * Right after a companion's turn the unicorn takes a Legendary Action, its Charging Horn: the board plays every cue the
 * moment brought, in order, and the picture is taken partway into the Legendary Action's tag; the journal's story tells
 * both its lines, the Legendary Action taken and the option used. Pictures at a desktop's 1280 by 800 and a phone's 400
 * by 860, each compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class LegendaryActionPicturesTest {
    private val glade = RecordedView.of("combat-legendary", adventure = "unicorn-glade")

    private fun theGlade(open: PlayScreen.Open? = null) =
        PlayScreen(glade.adventure, PlayScreen.Run.Playing(Page.of(aWalkAsRecorded(glade, GLADE_SEED))), open = open)

    private fun DesktopComposeUiTest.played(expected: String, width: WidthClass) {
        // Given
        mainClock.autoAdvance = false
        setContent {
            Box(Modifier.fillMaxSize().paper()) {
                aPlay(theGlade().copy(cues = glade.cues), width = width)
            }
        }

        // When: the cues before it played out, then most of the way into the Legendary Action
        var waited = 0L
        while (onAllNodesWithText(CHARGING_HORN, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) {
            check(waited < MOST_WAITED) { "No $CHARGING_HORN tag within ${MOST_WAITED}ms" }
            mainClock.advanceTimeBy(STEP)
            waited += STEP
        }
        mainClock.advanceTimeBy(INTO_A_LEGENDARY_ACTION)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the journal's story telling the unicorn's legendary action on a desktop`() = inADesktopWindow {
        // Given
        setContent { aPlay(theGlade(open = PlayScreen.Open.Journal), width = WidthClass.Desktop) }

        // When
        val actual = window()

        // Then
        assertPicture("legendary-glade-journal-desktop", actual)
    }

    @Test
    fun `the unicorn's charging horn taken in the glade on a desktop`() = inADesktopWindow { played("legendary-glade-desktop", WidthClass.Desktop) }

    @Test
    fun `the unicorn's charging horn taken in the glade on a phone`() = onAPhone { played("legendary-glade-phone", WidthClass.Phone) }

    private companion object {
        /** The seed the glade was recorded from. */
        const val GLADE_SEED = "glade-1"

        /** The Legendary Action's tag, its option's name. */
        const val CHARGING_HORN = "Charging Horn"

        /** How far the clock goes at a time while the cues before the Legendary Action play. */
        const val STEP = 50L

        /** The longest the cues before it may take. */
        const val MOST_WAITED = 20_000L

        /** Most of the way into a legendary action's 900ms, after its tag is first drawn. */
        const val INTO_A_LEGENDARY_ACTION = 500L
    }
}
