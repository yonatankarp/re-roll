package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CLOSE
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// Tam's stall in the whole game, under the bar: the keys and touches that reach it, or leave it, as a player meets them.
@OptIn(ExperimentalTestApi::class)
class StallInTheGameTest {
    private val atTheStall = aWalkAtTamsStall()
    private val answers = WatchedAnswers()

    /** The answers given since the stall opened. */
    private val given: List<Option.Id> get() = answers.asked.map { it.first }

    private fun ComposeUiTest.atTamsStall() {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(atTheStall) }, answers = remember { answers }) }
        begun()
    }

    /** The old road opened and begun, at the stall. */
    private fun ComposeUiTest.begun() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }
        settled()
    }

    @Test
    fun `once the party's sheets over a stall are put away a ware's number key trades it`() = inADesktopWindow {
        // Given
        atTamsStall()
        onNodeWithContentDescription(PARTY).performClick()
        settled()
        onNodeWithContentDescription(CLOSE).performClick()
        settled()
        val expected = listOf(Option.Id("buy:srd52:item/dagger"))

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Two) }
        settled()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a tap above the stall gives no answer`() = onAPhone {
        // Given
        atTamsStall()
        val expected = emptyList<Option.Id>()

        // When
        onAllNodes(isRoot()).onLast().performTouchInput { click(Offset(centerX, ABOVE_THE_SHEET)) }
        settled()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the platform's back at a stall leaves the stall`() = onAPhone {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(atTheStall) }, answers = remember { answers }) } }
        begun()
        val expected = listOf(checkNotNull(atTheStall.shop).leave)

        // When
        with(back) { pressBack() }
        settled()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the party's place at a stall opens the party's sheets over it`() = onAPhone {
        // Given
        atTamsStall()
        val expected = 1

        // When
        onNodeWithContentDescription(PARTY).performClick()
        settled()
        val actual = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, PARTY)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the party's sheets put away at a stall show the stall again and leave nothing`() = onAPhone {
        // Given
        atTamsStall()
        onNodeWithContentDescription(PARTY).performClick()
        settled()
        val expected = 1 to emptyList<Option.Id>()

        // When
        onNodeWithContentDescription(CLOSE).performClick()
        settled()
        val actual = onAllNodesWithText(DONE_TRADING).fetchSemanticsNodes().size to given

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The stall's way out. */
        const val DONE_TRADING = "Done trading"

        /** A height on a phone's window above the stall's sheet, over the page and the bar. */
        const val ABOVE_THE_SHEET = 120f
    }
}
