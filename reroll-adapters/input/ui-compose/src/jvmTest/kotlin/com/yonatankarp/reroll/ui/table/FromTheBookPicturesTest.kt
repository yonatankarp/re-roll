package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_TITLE
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test

// The old road's first scene with two invented boxes to read aloud: the button under its lines, then the drawer open.
@OptIn(ExperimentalTestApi::class)
class FromTheBookPicturesTest {
    private val boxes = listOf(
        "Wind combs the long grass by the road, and somewhere ahead a *bell* rings once.",
        "A milestone leans at the verge, its letters worn smooth.\n\nBeyond it the road climbs into the hills.",
    )

    @Test
    fun `the button on a desktop`() = inADesktopWindow { pictured("from-the-book-button-desktop", WidthClass.Desktop, open = false) }

    @Test
    fun `the button on a phone`() = onAPhone { pictured("from-the-book-button-phone", WidthClass.Phone, open = false) }

    @Test
    fun `the drawer on a desktop`() = inADesktopWindow { pictured("from-the-book-desktop", WidthClass.Desktop, open = true) }

    @Test
    fun `the drawer on a phone`() = onAPhone { pictured("from-the-book-phone", WidthClass.Phone, open = true) }

    private fun ComposeUiTest.pictured(name: String, width: WidthClass, open: Boolean) {
        val screen = theOldRoadAt("road", open = PlayScreen.Open.FromTheBook.takeIf { open }).copy(fromTheBook = boxes)
        setContent { aPlay(screen, width, still = true) }
        settled()
        onNodeWithText(if (open) THE_ROAD_TITLE else FROM_THE_BOOK, substring = true).assertExists()
        assertPicture(name, window())
    }
}
