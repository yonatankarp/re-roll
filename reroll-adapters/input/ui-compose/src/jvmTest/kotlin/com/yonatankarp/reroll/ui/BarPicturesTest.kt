package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.ui.fixtures.BROKEN
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test

/**
 * The bar's Menu, the camp, the phone's More and what the game page tells of its work, of a choice taken back and of
 * what failed, as pictures at a desktop's 1280 by 800 and a phone's 400 by 860. Each is compared with its committed
 * picture when CI verifies; the pictures are made on Linux by CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class BarPicturesTest {
    private val refused = PlayScreen(cardOf(THE_OLD_ROAD), PlayScreen.Run.Refused(Notice(CANNOT_BE_PLAYED, listOf(BROKEN))))

    @Test
    fun `the bar's menu open during a run on a desktop`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Menu), WidthClass.Desktop) }
        val expected = "bar-menu-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the bar's menu open during a run on a phone`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Menu), WidthClass.Phone) }
        val expected = "bar-menu-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the camp on a desktop`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Camp), WidthClass.Desktop) }
        val expected = "bar-camp-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the camp on a phone`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Camp), WidthClass.Phone) }
        val expected = "bar-camp-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `no rest now on a desktop, rest faded on the bar`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("fight", open = PlayScreen.Open.Camp), WidthClass.Desktop) }
        val expected = "bar-no-rest-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `more open on a phone`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.More), WidthClass.Phone) }
        val expected = "bar-more-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a choice taken back on a desktop`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.Undone), WidthClass.Desktop) }
        val expected = "play-undone-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an answer that failed on a phone`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.Failed(BROKEN)), WidthClass.Phone) }
        val expected = "play-failed-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the game at work on a desktop`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(busy = true), WidthClass.Desktop) }
        val expected = "play-busy-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a run that could not be begun on a phone`() = onAPhone {
        // Given
        setContent { aPlay(refused, WidthClass.Phone) }
        val expected = "play-refused-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
