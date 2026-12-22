package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import kotlin.test.Test

// An Android tablet is wide enough for the two pages, and names no key on them. Each hint is first seen with names, so
// its going is the platform's doing and not the layout's.
@OptIn(ExperimentalTestApi::class)
class NoKeyHintsTest {
    private var names by mutableStateOf<KeyNames?>(KeyNames(mac = false))

    private fun ComposeUiTest.hints() = onAllNodesWithContentDescription("Arrow keys", substring = true)

    private fun ComposeUiTest.theHintGoesWithTheNames() {
        hints().assertCountEquals(1)
        names = null
        waitForIdle()
        hints().assertCountEquals(0)
    }

    private fun ComposeUiTest.theShelf() = setContent {
        CompositionLocalProvider(LocalKeyNames provides names) {
            TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE), settings = theSettings(PACE))
        }
    }

    @Test
    fun `the shelf names no key where no key is named`() = inADesktopWindow {
        theShelf()
        waitForIdle()
        theHintGoesWithTheNames()
    }

    @Test
    fun `the setup names no key where no key is named`() = inADesktopWindow {
        theShelf()
        waitForIdle()
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitForIdle()
        theHintGoesWithTheNames()
    }
}
