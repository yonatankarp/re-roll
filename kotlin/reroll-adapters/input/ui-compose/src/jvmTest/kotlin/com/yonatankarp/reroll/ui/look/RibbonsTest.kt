package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals

// The journal's three ribbons, Story open first, each pressed or reached by key.
@OptIn(ExperimentalTestApi::class)
class RibbonsTest {
    private val journal = listOf(STORY, ROLLS, LEADS)

    private fun ComposeUiTest.theJournalsRibbons(open: String = STORY): () -> String {
        var shown by mutableStateOf(open)
        setContent { BookTheme { Ribbons(journal, shown, { it }, { shown = it }) } }
        return { shown }
    }

    @Test
    fun `the right arrow opens the ribbon after the one open`() = inADesktopWindow {
        // Given
        val shown = theJournalsRibbons()
        onNodeWithText(STORY).requestFocus()
        val expected = ROLLS

        // When
        onNodeWithText(STORY).performKeyInput { pressKey(Key.DirectionRight) }
        val actual = shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the left arrow from the first ribbon opens the last`() = inADesktopWindow {
        // Given
        val shown = theJournalsRibbons()
        onNodeWithText(STORY).requestFocus()
        val expected = LEADS

        // When
        onNodeWithText(STORY).performKeyInput { pressKey(Key.DirectionLeft) }
        val actual = shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the right arrow from the last ribbon opens the first`() = inADesktopWindow {
        // Given
        val shown = theJournalsRibbons(open = LEADS)
        onNodeWithText(LEADS).requestFocus()
        val expected = STORY

        // When
        onNodeWithText(LEADS).performKeyInput { pressKey(Key.DirectionRight) }
        val actual = shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with tab opens the next ribbon`() = inADesktopWindow {
        // Given
        val shown = theJournalsRibbons()
        onNodeWithText(STORY).requestFocus()
        val expected = ROLLS

        // When
        onNodeWithText(STORY).performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Tab) } }
        val actual = shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl and shift with tab open the ribbon before`() = inADesktopWindow {
        // Given
        val shown = theJournalsRibbons(open = ROLLS)
        onNodeWithText(ROLLS).requestFocus()
        val expected = STORY

        // When
        onNodeWithText(ROLLS).performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } } }
        val actual = shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tab alone opens no ribbon, so it still leaves the ribbons`() = inADesktopWindow {
        // Given
        val shown = theJournalsRibbons()
        onNodeWithText(STORY).requestFocus()
        val expected = STORY

        // When
        onNodeWithText(STORY).performKeyInput { pressKey(Key.Tab) }
        val actual = shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ribbons are read out as one group`() = inADesktopWindow {
        // Given
        theJournalsRibbons()
        val expected = 1

        // When
        val actual = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrow takes the keyboard to the ribbon it opens`() = inADesktopWindow {
        // Given
        theJournalsRibbons()
        onNodeWithText(STORY).requestFocus()
        val expected = listOf(ROLLS)

        // When
        onNodeWithText(STORY).performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        val actual = onNode(isFocused()).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ribbon is read out as a tab, only the open one selected`() = inADesktopWindow {
        // Given
        theJournalsRibbons(open = ROLLS)
        val expected = journal.associateWith { (Role.Tab to (it == ROLLS)) }

        // When
        val actual = journal.associateWith {
            val said = onNodeWithText(it).fetchSemanticsNode().config
            said.getOrNull(SemanticsProperties.Role) to (said.getOrNull(SemanticsProperties.Selected) == true)
        }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val STORY = "Story"
        const val ROLLS = "Rolls"
        const val LEADS = "Leads"
    }
}
