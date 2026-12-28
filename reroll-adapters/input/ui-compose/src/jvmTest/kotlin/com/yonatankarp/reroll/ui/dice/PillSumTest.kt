package com.yonatankarp.reroll.ui.dice

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The pill carries the total once the die keeps its natural face: the wizard's dagger, 13 with 6 added.
@OptIn(ExperimentalTestApi::class)
class PillSumTest {
    @Test
    fun `the pill gives the sum after the dm's line`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Pill(THE_DAGGER_THROWN) } }
        val expected = 1

        // When
        val actual = onAllNodesWithText(THE_DAGGERS_SUM).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pill with nothing added gives no sum`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Pill(THE_DAGGER_THROWN.copy(bonus = 0)) } }
        val expected = 0

        // When
        val actual = onAllNodesWithText(SUM_OF_NOTHING).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val THE_DAGGERS_SUM = "13 + 6 = 19"
        const val SUM_OF_NOTHING = "13 + 0 = 13"
    }
}
