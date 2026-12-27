package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import kotlin.test.Test
import kotlin.test.assertEquals

// The journal's story in the fight up the hill path: the rounds of the fight headed, and where the story stands at its
// foot.
@OptIn(ExperimentalTestApi::class)
class JournalStoryTest {
    private fun theStory(past: List<Line> = emptyList()): Pair<PlayScreen, Page> {
        val page = Page.of(aWalkIntoTheFight().copy(past = past))
        return theOldRoadOn(page, open = PlayScreen.Open.Journal) to page
    }

    @Test
    fun `each round of a fight is headed once in the story, where it changes`() = inADesktopWindow {
        // Given
        val past = listOf(
            Line(Line.Kind.Event, "Ash swings and misses.", Icon.Miss, round = 2),
            Line(Line.Kind.Event, "The goblin takes 3 damage.", round = 2),
            Line(Line.Kind.Event, "Ash swings and hits.", Icon.Hit, round = 3),
        )
        setContent { aPlay(theStory(past).first) }
        val expected = listOf("Round 2", "Round 3")

        // When
        val actual = onAllNodes(isHeading() and hasText("Round", substring = true)).fetchSemanticsNodes()
            .sortedBy { it.boundsInRoot.top }.map { it.config[SemanticsProperties.Text].single().text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the story's foot reads now and the title of the scene it stands in`() = inADesktopWindow {
        // Given
        val (screen, page) = theStory()
        setContent { aPlay(screen) }
        val expected = listOf(NOW, checkNotNull(page.title))

        // When
        val actual = onNodeWithText(NOW).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

        // Then
        assertEquals(expected, actual)
    }
}
