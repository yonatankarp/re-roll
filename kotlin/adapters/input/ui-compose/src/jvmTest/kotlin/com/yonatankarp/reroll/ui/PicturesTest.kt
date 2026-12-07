package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.HeldListing
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.PREFERRED
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aTypeSheet
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inASheetWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * The screens as pictures, each at a desktop's 1280 by 800 and a phone's 400 by 860, and at a tablet's width where the
 * screen differs there. Each is compared with its committed picture when CI verifies; the pictures are made on Linux by
 * CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class PicturesTest {
    @Test
    fun `the shelf in the frame on a desktop`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        val expected = "shelf-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf in the frame on a tablet`() = inATabletWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        val expected = "shelf-tablet"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf in the frame on a phone`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        val expected = "shelf-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf on a phone at the largest text`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        val expected = "shelf-phone-largest-text"

        // When
        repeat(LARGEST_STEP) { onNodeWithText(LARGER).performClick() }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf while it is listing on a desktop`() = inADesktopWindow {
        HeldListing().use { listing ->
            // Given
            setContent { ReRoll(listing) }
            val expected = "shelf-listing-desktop"

            // When
            val actual = window()

            // Then
            assertPicture(expected, actual)
        }
    }

    @Test
    fun `the shelf while it is listing on a phone`() = onAPhone {
        HeldListing().use { listing ->
            // Given
            setContent { ReRoll(listing) }
            val expected = "shelf-listing-phone"

            // When
            val actual = window()

            // Then
            assertPicture(expected, actual)
        }
    }

    @Test
    fun `an empty shelf on a desktop`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf()) }
        val expected = "shelf-empty-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an empty shelf on a phone`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf()) }
        val expected = "shelf-empty-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `about open in its drawer on a desktop`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        val expected = "drawer-desktop"

        // When
        onNodeWithText(ABOUT).performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `about open in its sheet on a phone`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        val expected = "drawer-phone"

        // When
        onNodeWithText(ABOUT).performClick()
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

    private companion object {
        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
