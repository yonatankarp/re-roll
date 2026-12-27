package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.AtTextSize
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.textsThatDoNotFit
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// A pick's details opened under its tile on a phone at the largest text: folded to the whole paragraphs that end within
// its few lines, never a paragraph cut short, until More unfolds the rest.
@OptIn(ExperimentalTestApi::class)
class DetailsFoldTest {
    @Test
    fun `details longer than the folded lines show their whole first paragraph and More`() = onAPhone {
        // Given
        opened(LONG)
        val expected = listOf(listOf(FIRST), listOf(MORE), emptyList())

        // When
        val actual = listOf(detailsShown(), buttons(), textsThatDoNotFit())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `More unfolds every paragraph of the details`() = onAPhone {
        // Given
        opened(LONG)
        val expected = listOf(listOf(LONG), listOf(LESS), emptyList())

        // When
        onNodeWithText(MORE).performClick()
        waitForIdle()
        val actual = listOf(detailsShown(), buttons(), textsThatDoNotFit())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a first paragraph longer than the folded lines shows whole, with More for the rest`() = onAPhone {
        // Given
        opened(LONGEST)
        val expected = listOf(listOf(LONG_FIRST), listOf(MORE), emptyList())

        // When
        val actual = listOf(detailsShown(), buttons(), textsThatDoNotFit())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `details within the folded lines show whole with no More`() = onAPhone {
        // Given
        opened(SHORT)
        val expected = listOf(listOf(SHORT), emptyList())

        // When
        val actual = listOf(detailsShown(), buttons())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a single paragraph longer than the folded lines shows whole with no More`() = onAPhone {
        // Given
        opened(LONG_FIRST)
        val expected = listOf(listOf(LONG_FIRST), emptyList(), emptyList())

        // When
        val actual = listOf(detailsShown(), buttons(), textsThatDoNotFit())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fold keeps every whole paragraph that ends within its lines, and no more`() = onAPhone {
        // Given
        opened(THREE)
        val expected = listOf(listOf("$TINY\n\n$TINY"), listOf(MORE), emptyList())

        // When
        val actual = listOf(detailsShown(), buttons(), textsThatDoNotFit())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fold ends at six lines, so a paragraph ending on the seventh is left for More`() = onAPhone {
        // Given
        opened(FOUR)
        val expected = listOf(listOf("$TINY\n\n$TINY\n\n$TINY"), listOf(MORE), emptyList())

        // When
        val actual = listOf(detailsShown(), buttons(), textsThatDoNotFit())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a recorded spell's one long paragraph opens on a phone without failing`() = onAPhone {
        // Given
        val creation = RecordedView.of("creation-skills").creation
        val choice = (creation.choices + creation.groups.flatMap { it.choices }).first { it.label.startsWith("Find Familiar") }
        // Drawn in a scroll, as the hero's making scrolls its picks.
        setContent {
            AtTextSize(TextSize.Largest) {
                BookTheme { Column(Modifier.verticalScroll(rememberScrollState())) { DetailsInsert(choice.copy(selected = true), 0, 2, WidthClass.Phone, null) {} } }
            }
        }
        waitForIdle()
        val expected = emptyList<String>()

        // When
        val actual = textsThatDoNotFit()

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.opened(detail: String) {
        val choice = Creation.Choice(Option.Id("lantern"), "Lantern Folk", "Keepers of the road's lamps.", detail, selected = true, recommended = false)
        setContent { AtTextSize(TextSize.Largest) { BookTheme { DetailsInsert(choice, 0, 2, WidthClass.Phone, null) {} } } }
        waitForIdle()
    }

    /** The details' words as drawn: the texts that name the folk. */
    private fun ComposeUiTest.detailsShown(): List<String> =
        onAllNodesWithText(FOLK, substring = true).fetchSemanticsNodes()
            .map { node -> node.config[SemanticsProperties.Text].joinToString { it.text } }

    private fun ComposeUiTest.buttons(): List<String> = listOf(MORE, LESS).filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

    private companion object {
        const val FOLK = "Lantern Folk "
        const val FIRST = "Lantern Folk walk the old roads by night, trimming the wicks of the waystones and keeping the dark " +
            "at the edges of the road, where travellers rarely look and never linger after the bells."
        const val SECOND = "Lantern Folk Traits. Lamplight, Long Walk, Road Sense and Wick Trimming, each told in its own entry."
        const val LONG = "$FIRST\n\n$SECOND"
        const val LONG_FIRST = "$FIRST Their lanterns are older than the road itself, and each keeper learns the names of every " +
            "stone between two towns before they are trusted with a flame of their own, walking it twice in every season."
        const val LONGEST = "$LONG_FIRST\n\n$SECOND"
        const val TINY = "Lantern Folk walk at night."
        const val THREE = "$TINY\n\n$TINY\n\n$FIRST"

        // Four paragraphs of a line each, a blank line between: seven lines, the last paragraph ending on the seventh.
        const val FOUR = "$TINY\n\n$TINY\n\n$TINY\n\n$TINY"
        const val SHORT = "Lantern Folk keep the lamps."
    }
}
