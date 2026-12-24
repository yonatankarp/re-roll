package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.paper
import com.yonatankarp.reroll.ui.table.PlayScreen
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test

/**
 * The fight in the unicorn's glade, a test adventure fielding the srd52 unicorn, as the harness recorded it from its
 * seed: right after a companion's turn the unicorn takes a Legendary Action, its Charging Horn, which plays over the board
 * partway with its tag, and the journal's story tells both its lines, the Legendary Action taken and the option used. Pictures at a
 * desktop's 1280 by 800 and a phone's 400 by 860, each compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class LegendaryActionPicturesTest {
    private fun DesktopComposeUiTest.played(expected: String, width: WidthClass) {
        // Given
        val glade = RecordedView.of("combat-legendary", adventure = "unicorn-glade")
        val walk = aWalkInTheFight(view = glade, told = glade.told)
        mainClock.autoAdvance = false
        setContent {
            Box(Modifier.fillMaxSize().paper()) {
                aPlay(theOldRoadOn(Page.of(walk)).copy(cues = glade.cues.filterIsInstance<Cue.Legendary>()), width = width)
            }
        }

        // When
        mainClock.advanceTimeBy(INTO_A_LEGENDARY_ACTION)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the journal's story telling the unicorn's legendary action on a desktop`() = inADesktopWindow {
        // Given
        val glade = RecordedView.of("combat-legendary", adventure = "unicorn-glade")
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(view = glade, told = glade.told)), open = PlayScreen.Open.Journal), width = WidthClass.Desktop) }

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
        /** Most of the way into a legendary action's 900ms. */
        const val INTO_A_LEGENDARY_ACTION = 550L
    }
}
