package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BACK
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// From the shelf to the setup of the adventure picked and back, through the game's own routes.
@OptIn(ExperimentalTestApi::class)
class SetupRouteTest {
    @Test
    fun `picking an adventure on the shelf opens its setup with its settings`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE), theSettings(PACE)) }
        val expected = listOf(0, 1, 1)

        // When
        onNodeWithText(titleOf(MERE_LANE)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        val actual = listOf(CHOOSE_AN_ADVENTURE, titleOf(MERE_LANE), "Steady").map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the setup opened from the shelf shows the adventure's levels and blurb`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, THE_LIGHTHOUSE), theSettings()) }
        val expected = listOf(1, 1)

        // When
        onNodeWithText(titleOf(THE_LIGHTHOUSE)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        val actual = listOf("Levels 1-3", "The lamp has gone dark.").map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice made in the setup stays chosen`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        val expected = listOf("Swift")

        // When
        onNodeWithText("Swift").performClick()
        val actual = listOf("Slow", "Steady", "Swift").filter { onAllNodes(isSelected()).fetchSemanticsNodes().any { node -> node.label.substringBefore(", ") == it } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back on the setup returns to the shelf`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitForIdle()
        val expected = listOf(1, 0)

        // When
        onNodeWithText(BACK).performClick()
        waitForIdle()
        val actual = listOf(CHOOSE_AN_ADVENTURE, BACK).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the platforms back on the setup returns to the shelf`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) } }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitForIdle()
        val expected = listOf(1, 0)

        // When
        with(back) { pressBack() }
        val actual = listOf(CHOOSE_AN_ADVENTURE, BACK).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    /** What a node says, its texts joined. */
    private val androidx.compose.ui.semantics.SemanticsNode.label: String
        get() = config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }.joinToString { it.text }
}
