package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.MORE
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.STORY
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.table.PlayScreen
import com.yonatankarp.reroll.ui.table.bar
import kotlin.test.Test
import kotlin.test.assertEquals

// The phone's bar at its foot during a run: Story, Party, Journal and More, the one in view gold.
@OptIn(ExperimentalTestApi::class)
class BottomBarTest {
    private val intents = PressedOnTheBar()

    private fun ComposeUiTest.theBottomBarOver(screen: PlayScreen) = setContent { BookTheme { BottomBar(screen.bar(intents) {}) } }

    /** The places of the bar, each by what it is read out as, and which of them is selected. */
    private fun ComposeUiTest.places(): List<Pair<String, Boolean>> =
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.ContentDescription].joinToString() to it.config[SemanticsProperties.Selected] }

    @Test
    fun `with nothing open over the page story is the place selected`() = onAPhone {
        // Given
        theBottomBarOver(theOldRoadAt("road"))
        val expected = listOf(STORY to true, PARTY to false, JOURNAL to false, MORE to false)

        // When
        val actual = places()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the party's drawer open party is the place selected`() = onAPhone {
        // Given
        theBottomBarOver(theOldRoadAt("road", open = PlayScreen.Open.Party))
        val expected = listOf(STORY to false, PARTY to true, JOURNAL to false, MORE to false)

        // When
        val actual = places()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with more open more is the place selected`() = onAPhone {
        // Given
        theBottomBarOver(theOldRoadAt("road", open = PlayScreen.Open.More))
        val expected = listOf(STORY to false, PARTY to false, JOURNAL to false, MORE to true)

        // When
        val actual = places()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `journal pressed opens the journal`() = onAPhone {
        // Given
        theBottomBarOver(theOldRoadAt("road"))
        val expected = listOf(JOURNAL)

        // When
        onNodeWithContentDescription(JOURNAL).performClick()
        val actual = intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `story pressed with the journal open puts it away`() = onAPhone {
        // Given
        theBottomBarOver(theOldRoadAt("road", open = PlayScreen.Open.Journal))
        val expected = listOf(STORY)

        // When
        onNodeWithContentDescription(STORY).performClick()
        val actual = intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the place selected pressed again does nothing`() = onAPhone {
        // Given
        theBottomBarOver(theOldRoadAt("road", open = PlayScreen.Open.Party))
        val expected = emptyList<String>()

        // When
        onNodeWithContentDescription(PARTY).performClick()
        val actual = intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with no party has party said to be unavailable, and pressing it does nothing`() = onAPhone {
        // Given
        theBottomBarOver(theOldRoadAt("road", party = false))
        val expected = true to emptyList<String>()

        // When
        val unavailable = SemanticsProperties.Disabled in onNodeWithContentDescription(PARTY).fetchSemanticsNode().config
        onNodeWithContentDescription(PARTY).performClick()
        val actual = unavailable to intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the bar stands at the window's foot below the page`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadAt("road"), WidthClass.Phone) }
        val expected = true to true

        // When
        val window = onRoot().getUnclippedBoundsInRoot()
        val story = onNodeWithContentDescription(STORY).getUnclippedBoundsInRoot()
        val actual = (window.bottom - story.bottom < Sizes.fingertip) to (story.bottom - story.top >= Sizes.bottomBar)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the bar's own buttons stand in for the bar at the foot`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road")) }
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription(STORY).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }
}
