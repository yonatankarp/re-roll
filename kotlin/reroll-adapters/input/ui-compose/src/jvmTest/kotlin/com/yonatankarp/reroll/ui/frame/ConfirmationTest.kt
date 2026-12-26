package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.ui.fixtures.colours
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ConfirmationTest {
    @Test
    fun `keep playing is answered by its own button`() = inADesktopWindow {
        // Given
        val answers = mutableListOf<String>()
        setContent { BookTheme { anEndingQuestion(answers) } }
        val expected = listOf(KEEP)

        // When
        onNodeWithText(KEEP).performClick()
        val actual = answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending the adventure is answered by its own button`() = inADesktopWindow {
        // Given
        val answers = mutableListOf<String>()
        setContent { BookTheme { anEndingQuestion(answers) } }
        val expected = listOf(LEAVE)

        // When
        onNodeWithText(LEAVE).performClick()
        val actual = answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the question is shown with both answers`() = inADesktopWindow {
        // Given
        setContent { BookTheme { anEndingQuestion(mutableListOf()) } }
        val expected = listOf(QUESTION, BODY, KEEP, LEAVE)

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `putting the question away keeps playing`() = inADesktopWindow {
        // Given
        val answers = mutableListOf<String>()
        setContent { BookTheme { anEndingQuestion(answers) } }
        val expected = listOf(KEEP)

        // When
        onAllNodes(isRoot()).onFirst().performTouchInput { click(topLeft) }
        waitForIdle()
        val actual = answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keep playing holds the keyboard as the letter opens`() = inADesktopWindow {
        // Given
        setContent { BookTheme { anEndingQuestion(mutableListOf()) } }
        val expected = listOf(KEEP)

        // When
        waitForIdle()
        val actual = onAllNodes(isFocused()).onLast().fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc keeps playing`() = inADesktopWindow {
        // Given
        val answers = mutableListOf<String>()
        setContent { BookTheme { anEndingQuestion(answers) } }
        waitForIdle()
        val expected = listOf(KEEP)

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        val actual = answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the question is the letter's title, told to a screen reader as its pane`() = inADesktopWindow {
        // Given
        setContent { BookTheme { anEndingQuestion(mutableListOf()) } }
        val expected = 1

        // When
        val actual = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, QUESTION)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the answer that leaves is never the one to prefer, a quiet button outlined in the gold rule`() = inADesktopWindow {
        // Given
        setContent { BookTheme { anEndingQuestion(mutableListOf()) } }
        val expected = true

        // When
        val actual = Scheme.Light.edge in onNode(hasText(LEAVE) and hasClickAction()).colours()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the answer that leaves writes its words in danger's red`() = inADesktopWindow {
        // Given
        setContent { BookTheme { anEndingQuestion(mutableListOf()) } }
        val expected = true

        // When
        val actual = Scheme.Light.danger in onNode(hasText(LEAVE) and hasClickAction()).colours()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the answer that keeps writes its words in ink`() = inADesktopWindow {
        // Given
        setContent { BookTheme { anEndingQuestion(mutableListOf()) } }
        val expected = false

        // When
        val actual = Scheme.Light.danger in onNode(hasText(KEEP) and hasClickAction()).colours()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val QUESTION = "End the adventure here?"
        const val BODY = "This choice ends the adventure here."
        const val KEEP = "Keep playing"
        const val LEAVE = "End the adventure"
    }

    @Composable
    private fun anEndingQuestion(answers: MutableList<String>) {
        Confirmation(QUESTION, BODY, KEEP, LEAVE, onKeep = { answers += KEEP }, onLeave = { answers += LEAVE })
    }
}
