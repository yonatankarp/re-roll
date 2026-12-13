package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.makingAHero
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// A phone's Back button or gesture while a hero is made on the old road, as the goblin ambush recorded its ways in: back
// to every way in from past them, as Esc and the bar's Back go, and leaving from the ways in themselves.
@OptIn(ExperimentalTestApi::class)
class PhoneBackWhileMakingTest {
    private val readyHeroes = "Pick a ready hero"

    private val leaving = "Leave this adventure?"

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.atTheWaysIn(back: PlatformBack) {
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), starts = makingAHero("creation-ways-in")) } }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(readyHeroes) }
    }

    @Test
    fun `back from past the ways in looks at every way in again, asking nothing`() = onAPhone {
        // Given
        val back = PlatformBack()
        atTheWaysIn(back)
        onNodeWithText(readyHeroes).performClick()
        waitForIdle()
        val expected = true to false

        // When
        with(back) { pressBack() }
        val actual = shows(readyHeroes) to shows(leaving)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back at the ways in, with nothing to take back, asks before leaving`() = onAPhone {
        // Given
        val back = PlatformBack()
        atTheWaysIn(back)
        val expected = true

        // When
        with(back) { pressBack() }
        val actual = shows(leaving)

        // Then
        assertEquals(expected, actual)
    }
}
