package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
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
        val expected = listOf(QUESTION, KEEP, LEAVE)

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val QUESTION = "This choice ends the adventure here."
        const val KEEP = "Keep playing"
        const val LEAVE = "End the adventure"
    }

    @Composable
    private fun anEndingQuestion(answers: MutableList<String>) {
        Confirmation(QUESTION, KEEP, LEAVE, onKeep = { answers += KEEP }, onLeave = { answers += LEAVE })
    }
}
