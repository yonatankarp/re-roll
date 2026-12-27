package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.ui.fixtures.APACHE_LICENCE
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.DND_DIFFICULTY
import com.yonatankarp.reroll.ui.fixtures.DND_LEVEL_UP_HP
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.OMENS
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PREFERRED
import com.yonatankarp.reroll.ui.fixtures.THE_FERRY
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_MILL
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ORCHARD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aTypeSheet
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.covers
import com.yonatankarp.reroll.ui.fixtures.coversDrawn
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inASheetWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.openAbout
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.MenuTab
import kotlin.test.Test

/**
 * The screens as pictures, each at a desktop's 1280 by 800 and a phone's 400 by 860, and at a tablet's width where the
 * screen differs there; the shelf's and the setup's once their covers are drawn. Each is compared with its committed picture when CI verifies; the pictures are made on Linux by
 * CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class PicturesTest {
    @Test
    fun `the shelf in the frame on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        val expected = "shelf-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf in the frame on a tablet`() = inATabletWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        val expected = "shelf-tablet"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf in the frame on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        val expected = "shelf-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf on a phone at the largest text`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        val expected = "shelf-phone-largest-text"

        // When
        largerBy(LARGEST_STEP)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an empty shelf on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf()) }
        val expected = "shelf-empty-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an empty shelf on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf()) }
        val expected = "shelf-empty-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `about open in its drawer on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        val expected = "drawer-desktop"

        // When
        openAbout()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the end of about scrolled to in the settings sheet on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        val expected = "drawer-phone"

        // When
        openAbout()
        onNodeWithText(APACHE_LICENCE).performScrollTo()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the sound settings open in their drawer on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        val expected = "sound-desktop"

        // When
        openTheMenu()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the settings open in their sheet on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        val expected = "sound-phone"

        // When
        openTheMenu()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `at the table opens with its odds in words switch on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        openTheMenu()
        val expected = "at-the-table-desktop"

        // When
        onNodeWithText(MenuTab.Table.label).performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `at the table opens with its odds in words switch on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        openTheMenu()
        val expected = "at-the-table-phone"

        // When
        onNodeWithText(MenuTab.Table.label).performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf in the night scheme on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), dark = true) }
        coversDrawn(2)
        val expected = "shelf-dark-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the settings in the night scheme on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), dark = true) }
        coversDrawn(2)
        val expected = "sound-dark-phone"

        // When
        openTheMenu()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the colour and type sheet with the keyboard on the button to prefer`() = inASheetWindow {
        // Given
        setContent { aTypeSheet() }
        val expected = "type-sheet"

        // When
        settled()
        onNodeWithText(PREFERRED).requestFocus()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a shelf past a handful with its filter on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*PAST_A_HANDFUL)) }
        // The right page's first row, the old road's cover and the mill's leather plate; the rest wait on the pages after.
        coversDrawn(1)
        val expected = "shelf-filter-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a shelf filtered by a word on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(*PAST_A_HANDFUL)) }
        coversDrawn(2)
        val expected = "shelf-filter-phone"

        // When
        onNode(hasSetTextAction()).performTextInput("the")
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a shelf filtered by a word no title has on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*PAST_A_HANDFUL)) }
        val expected = "shelf-filter-empty-desktop"

        // When
        onNode(hasSetTextAction()).performTextInput("dragon")
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the setup with the rule system's settings on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE, OMENS)) }
        val expected = "setup-desktop"

        // When
        openTheSetupOf(THE_OLD_ROAD)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the setup in the night scheme on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE, OMENS), dark = true) }
        val expected = "setup-dark-desktop"

        // When
        openTheSetupOf(THE_OLD_ROAD)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the setup with the rule system's settings on a tablet`() = inATabletWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE, OMENS)) }
        val expected = "setup-tablet"

        // When
        openTheSetupOf(THE_OLD_ROAD)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the setup with the rule system's settings on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE, OMENS)) }
        val expected = "setup-phone"

        // When
        openTheSetupOf(THE_OLD_ROAD)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the setup with d&d's difficulty and hit points at level up on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(DND_DIFFICULTY, DND_LEVEL_UP_HP)) }
        val expected = "setup-hit-points-desktop"

        // When
        openTheSetupOf(THE_OLD_ROAD)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the setup with d&d's hit points at level up scrolled to on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(DND_DIFFICULTY, DND_LEVEL_UP_HP)) }
        val expected = "setup-hit-points-phone"

        // When
        openTheSetupOf(THE_OLD_ROAD)
        onNodeWithText("Ask each time").performScrollTo()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the setup of an adventure whose rules ask nothing on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_LIGHTHOUSE)) }
        val expected = "setup-plain-desktop"

        // When
        onNodeWithText(titleOf(THE_LIGHTHOUSE)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the setup of an adventure whose rules ask nothing on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = "setup-plain-phone"

        // When
        openTheSetupOf(THE_OLD_ROAD)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    /** Picks [adventure] on the shelf and waits for its setup, cover and all. */
    private fun ComposeUiTest.openTheSetupOf(adventure: String) {
        coversDrawn(1)
        onNodeWithText(titleOf(adventure)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() && covers() == 1 }
    }

    private companion object {
        /** Six adventures, one past the handful a shelf shows without a filter. */
        val PAST_A_HANDFUL = arrayOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE, THE_FERRY, THE_MILL, THE_ORCHARD)

        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
