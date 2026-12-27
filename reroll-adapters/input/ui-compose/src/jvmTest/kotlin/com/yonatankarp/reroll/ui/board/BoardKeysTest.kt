package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test
import kotlin.test.assertEquals

// The board's zoom keys, the owner's: ] zooms in, [ zooms out and F fits the map wherever the keyboard is, while the
// number keys keep picking the turn's choices and Ctrl, ⌘ and Alt keep their own keys.
@OptIn(ExperimentalTestApi::class)
class BoardKeysTest {
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight()))

    @Test
    fun `the right bracket zooms the board in`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = true

        // When
        keys { pressKey(Key.RightBracket) }
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the left bracket zooms the board back out`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        keys { pressKey(Key.RightBracket) }
        val expected = false

        // When
        keys { pressKey(Key.LeftBracket) }
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `f fits the whole map again`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        keys {
            pressKey(Key.RightBracket)
            pressKey(Key.RightBracket)
        }
        val expected = false

        // When
        keys { pressKey(Key.F) }
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the right bracket with ctrl held is not the boards`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = false

        // When
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.RightBracket) } }
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the right bracket with the command key held is not the boards`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = false

        // When
        keys { withKeyDown(Key.MetaLeft) { pressKey(Key.RightBracket) } }
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the right bracket with alt held is not the boards`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = false

        // When
        keys { withKeyDown(Key.AltLeft) { pressKey(Key.RightBracket) } }
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside the board 0 still picks the turns tenth choice`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theFight, onChoose = { chosen += it.option }) }
        val expected = listOf(requireNotNull(theFight.page).numbered[TENTH].option)

        // When
        keys { pressKey(Key.Zero) }
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside the board minus still picks the turns eleventh choice`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theFight, onChoose = { chosen += it.option }) }
        val expected = listOf(requireNotNull(theFight.page).numbered[ELEVENTH].option)

        // When
        keys { pressKey(Key.Minus) }
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside the board equals still picks the turns twelfth choice`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theFight, onChoose = { chosen += it.option }) }
        val expected = listOf(requireNotNull(theFight.page).numbered[TWELFTH].option)

        // When
        keys { pressKey(Key.Equals) }
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the right bracket does not zoom the board under the open journal`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(requireNotNull(theFight.page), open = PlayScreen.Open.Journal)) }
        val expected = false

        // When
        keys { pressKey(Key.RightBracket) }
        val actual = zoomsOut()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the zoom keys are told under the board on a desktop`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription(ZOOM_KEYS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a phone played by touch tells no keys`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription(ZOOM_KEYS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.keys(press: KeyInjectionScope.() -> Unit) {
        onAllNodes(isRoot()).onFirst().performKeyInput(press)
        waitForIdle()
    }

    /** Whether the board can be zoomed out, as it can only once zoomed in from fitted. */
    private fun ComposeUiTest.zoomsOut(): Boolean =
        onNodeWithContentDescription(ZOOM_OUT).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Disabled) == null

    private companion object {
        /** Where 0, after 9, falls among the numbered choices. */
        const val TENTH = 9

        /** Where −, after 0, falls. */
        const val ELEVENTH = 10

        /** Where =, after −, falls. */
        const val TWELFTH = 11
    }
}
