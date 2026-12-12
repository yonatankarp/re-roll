package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road zoomed by the mouse's wheel with Ctrl or ⌘ held, and left as it is by the wheel alone.
@OptIn(ExperimentalTestApi::class)
class BoardWheelTest {
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight()))

    @Test
    fun `the wheel turned away with ctrl held zooms the board in`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = true

        // When
        wheeledAway(held = Key.CtrlLeft)
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wheel turned away with command held zooms the board in`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = true

        // When
        wheeledAway(held = Key.MetaLeft)
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wheel turned away alone leaves the board fitted`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = false

        // When
        wheeledAway(held = null)
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    /** Turns the wheel a notch away over the board's middle, with [held] down, if any. */
    private fun ComposeUiTest.wheeledAway(held: Key?) {
        held?.let { key -> onAllNodes(isRoot()).onFirst().performKeyInput { keyDown(key) } }
        onNodeWithTag(BOARD).performMouseInput {
            moveTo(center)
            scroll(-1f)
        }
        held?.let { key -> onAllNodes(isRoot()).onFirst().performKeyInput { keyUp(key) } }
        waitForIdle()
    }

    /** Whether the board can be zoomed out, as it can only once zoomed in from fitted. */
    private fun ComposeUiTest.zoomsOut(): Boolean =
        onNodeWithContentDescription(ZOOM_OUT).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Disabled) == null
}
