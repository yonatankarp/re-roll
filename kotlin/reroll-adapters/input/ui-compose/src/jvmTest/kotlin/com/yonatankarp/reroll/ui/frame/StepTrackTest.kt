package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The steps of making a hero along the bar, as the goblin ambush recorded an elf wizard's at its abilities, and the
// seven steps before any is entered, at the ways in.
@OptIn(ExperimentalTestApi::class)
class StepTrackTest {
    private val atTheAbilities = RecordedView.of("creation-abilities").creation.steps
    private val atTheWaysIn = RecordedView.of("creation-ways-in").creation.steps

    private fun ComposeUiTest.theTrack(steps: List<Creation.Step>, width: WidthClass = WidthClass.Desktop, onStep: (Option.Id) -> Unit = {}) =
        setContent { BookTheme { StepTrack(steps, width, onStep) } }

    private fun read(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(title))

    @Test
    fun `the step the making stands at is read out as current and is not a link`() = inADesktopWindow {
        // Given
        theTrack(atTheAbilities)
        val expected = false

        // When
        val actual = SemanticsActions.OnClick in onNode(read("Abilities") and hasStateDescription(CURRENT)).fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step done is read out as done and goes back to it`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        theTrack(atTheAbilities) { given += it }
        val expected = listOf(Option.Id("at:species"))

        // When
        onNode(read("Species") and hasStateDescription(DONE)).performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step to come is read out as to do and is not a link, though it has an answer`() = inADesktopWindow {
        // Given
        theTrack(atTheAbilities)
        val expected = false

        // When
        val actual = SemanticsActions.OnClick in onNode(read("Review") and hasStateDescription(TO_DO)).fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the steps done are links along the bar`() = inADesktopWindow {
        // Given
        theTrack(atTheAbilities)
        val expected = listOf("Species", "Class", "Background")

        // When
        val actual = onAllNodes(hasClickAction()).fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription].joinToString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `before any step is entered all seven stand along the bar, each to do, none a link`() = inADesktopWindow {
        // Given
        theTrack(atTheWaysIn)
        val expected = listOf("Species", "Class", "Background", "Abilities", "Skills & spells", "Name", "Review") to 0

        // When
        val actual = atTheWaysIn.map { it.title }.filter { onAllNodes(read(it) and hasStateDescription(TO_DO)).fetchSemanticsNodes().size == 1 } to
            onAllNodes(hasClickAction()).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the current step is told over how far along it is`() = onAPhone {
        // Given
        theTrack(atTheAbilities, WidthClass.Phone)
        val expected = listOf("Abilities", "Step 4 of 7")

        // When
        val actual = expected.filter { onAllNodesWithText(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the current step is read out as one, with how far along it is`() = onAPhone {
        // Given
        theTrack(atTheAbilities, WidthClass.Phone)
        val expected = 1

        // When
        val actual = onAllNodes(read("Abilities, $CURRENT, 4 of 7")).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }
}
