package com.yonatankarp.reroll.ui.look

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import kotlin.test.Test
import kotlin.test.assertEquals

// The seal on a numbered card's corner, shown only where keys are named.
@OptIn(ExperimentalTestApi::class)
class BookCardSealTest {
    @Test
    fun `on a desktop a numbered card carries its key's seal`() = inADesktopWindow {
        // Given
        setContent { BookTheme { BookCard({}, number = 3) { Text(WORDS) } } }
        val expected = 1

        // When
        val actual = onAllNodesWithText("3").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a numbered card carries no seal`() = onAPhone {
        // Given
        setContent { BookTheme { BookCard({}, number = 3) { Text(WORDS) } } }
        val expected = 0

        // When
        val actual = onAllNodesWithText("3").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val WORDS = "A card"
    }
}
