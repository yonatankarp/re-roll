package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.ui.fixtures.GOING_DOWN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkThroughTheQuietHouse
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test

// The quiet house's porch, a scene that reads as nothing: its title and its one choice, under the painting.
@OptIn(ExperimentalTestApi::class)
class QuietScenePicturesTest {
    @Test
    fun `a scene that reads as nothing on a desktop`() = inADesktopWindow { pictured("quiet-scene-desktop", WidthClass.Desktop) }

    @Test
    fun `a scene that reads as nothing on a phone`() = onAPhone { pictured("quiet-scene-phone", WidthClass.Phone) }

    private fun ComposeUiTest.pictured(name: String, width: WidthClass) {
        setContent { aPlay(theOldRoadOn(Page.of(aWalkThroughTheQuietHouse())), width, still = true) }
        settled()
        onNodeWithText(GOING_DOWN, substring = true).assertExists()
        assertPicture(name, window())
    }
}
