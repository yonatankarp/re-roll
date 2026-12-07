package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aTypeSheet
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inASheetWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.picture
import kotlin.test.Test

/**
 * The screens as pictures, each at a desktop's 1280 by 800 and a phone's 400 by 860. Each is compared with its committed
 * picture when CI verifies; the pictures are made on Linux by CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class PicturesTest {
    @Test
    fun `the shelf in the frame on a desktop`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }

        // When
        val actual = "shelf-desktop"

        // Then
        picture(actual)
    }

    @Test
    fun `the shelf in the frame on a phone`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }

        // When
        val actual = "shelf-phone"

        // Then
        picture(actual)
    }

    @Test
    fun `an empty shelf on a desktop`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf()) }

        // When
        val actual = "shelf-empty-desktop"

        // Then
        picture(actual)
    }

    @Test
    fun `an empty shelf on a phone`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf()) }

        // When
        val actual = "shelf-empty-phone"

        // Then
        picture(actual)
    }

    @Test
    fun `about open in its drawer on a desktop`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }

        // When
        onNodeWithText(ABOUT).performClick()
        val actual = "drawer-desktop"

        // Then
        picture(actual)
    }

    @Test
    fun `about open in its sheet on a phone`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }

        // When
        onNodeWithText(ABOUT).performClick()
        val actual = "drawer-phone"

        // Then
        picture(actual)
    }

    @Test
    fun `the colour and type sheet`() = inASheetWindow {
        // Given
        setContent { aTypeSheet() }

        // When
        val actual = "type-sheet"

        // Then
        picture(actual)
    }
}
