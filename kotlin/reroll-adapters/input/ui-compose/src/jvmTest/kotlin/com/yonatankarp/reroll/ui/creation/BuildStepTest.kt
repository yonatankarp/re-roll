package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aCreationStep
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals

// A step of building a hero, as the goblin ambush recorded an elf wizard's: the steps along the top, the step's groups
// of picks, the scores' steppers, the review and the way on.
@OptIn(ExperimentalTestApi::class)
class BuildStepTest {
    private val theAbilities = RecordedView.of("creation-abilities").creation
    private val theSkills = RecordedView.of("creation-skills").creation

    @Test
    fun `the step the making stands at is read out as current and is not a button`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theAbilities) }
        val expected = false

        // When
        val actual = SemanticsActions.OnClick in onNode(hasText("Abilities") and hasStateDescription(CURRENT)).fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step done is read out as done and goes back to it`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theAbilities, onPick = { given += it }) }
        val expected = listOf(Option.Id("at:species"))

        // When
        onNode(hasStateDescription(DONE) and SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Species"))).performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step to come is read out as to do and goes to it`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theAbilities, onPick = { given += it }) }
        val expected = listOf(Option.Id("at:review"))

        // When
        onNode(hasStateDescription(TO_DO) and SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Review"))).performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick the hero has is checked and one it has not is not`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theSkills) }
        val expected = listOf(ToggleableState.On, ToggleableState.Off)

        // When
        val actual = listOf("Investigation", "Medicine").map { onNode(hasText(it)).fetchSemanticsNode().config[SemanticsProperties.ToggleableState] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick suggested carries its badge whether the hero has it or not, and one not suggested has none`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theSkills) }
        val expected = listOf(true, true, false)

        // When
        val actual = listOf("Investigation", "Perception", "Medicine").map { label ->
            onNode(hasText(label)).fetchSemanticsNode().config[SemanticsProperties.Text].any { it.text == SUGGESTED }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a chip the hero has already is not given again`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theSkills, onPick = { given += it }) }
        val expected = emptyList<Option.Id>()

        // When
        onNode(hasText("Investigation") and isOn()).performScrollTo().performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a chip the hero has not got is given`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theSkills, onPick = { given += it }) }
        val expected = listOf(Option.Id("pick:skills=religion|medicine"))

        // When
        onNodeWithText("Medicine").performScrollTo().performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card the hero has already is given again, as the step asks`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(RecordedView.of("creation-species").creation, onPick = { given += it }) }
        val expected = listOf(Option.Id("species:srd52:species/dwarf"))

        // When
        onNodeWithText("Dwarf").performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folded group shows its picks only once unfolded`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theSkills) }
        val before = onAllNodesWithText("Mage Hand (story only)").fetchSemanticsNodes().size
        val expected = 0 to 1

        // When
        onAllNodesWithText("More, for the story only")[0].performScrollTo().performClick()
        val actual = before to onAllNodesWithText("Mage Hand (story only)").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folded group holding a pick the hero has starts unfolded`() = inADesktopWindow {
        // Given
        val mending = Creation.Choice(Option.Id("pick:mending"), "Mending (story only)", null, null, selected = true, recommended = false)
        val folded = Creation.Group("More, for the story only", null, Creation.Group.Layout.Chips, listOf(mending), folded = true)
        setContent { aCreationStep(aStep(groups = listOf(folded))) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("Mending (story only)").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a score at the end of its range cannot be lowered`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theAbilities) }
        val expected = true

        // When
        val actual = SemanticsProperties.Disabled in onNodeWithContentDescription("$LOWER Strength").fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a score at the end of its range gives nothing when its sign is pressed`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theAbilities, onPick = { given += it }) }
        val expected = emptyList<Option.Id>()

        // When
        onNodeWithContentDescription("$RAISE Intelligence").performScrollTo().performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a score raised gives the answer that raises it`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theAbilities, onPick = { given += it }) }
        val expected = listOf(Option.Id("scores:str=10,dex=13,con=14,int=15,wis=12,cha=8"))

        // When
        onNodeWithContentDescription("$RAISE Strength").performScrollTo().performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the steppers follow the first group and come before the rest`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theAbilities) }
        val expected = listOf("How to set your scores", "Raising one score swaps it with the next.", "Sage raises")

        // When
        val actual = expected.sortedBy { onAllNodesWithText(it)[0].fetchSemanticsNode().positionInRoot.y }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thing chosen is changed by the button beside it`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(RecordedView.of("creation-review").creation, onPick = { given += it }) }
        val expected = listOf(Option.Id("at:background"))

        // When
        onNodeWithContentDescription("$CHANGE Background").performScrollTo().performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the way on gives its answer`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(RecordedView.of("creation-review").creation, onPick = { given += it }) }
        val expected = listOf(Option.Id("accept"))

        // When
        onNodeWithText("Begin the adventure").performScrollTo().performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the name step offers the name suggested and no field to type one`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(RecordedView.of("creation-name").creation) }
        val expected = listOf(true, true, false)

        // When
        val actual = listOf(
            onAllNodesWithText("Call your hero anything you like.").fetchSemanticsNodes().isNotEmpty(),
            onAllNodesWithText("Next: Review").fetchSemanticsNodes().isNotEmpty(),
            onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty(),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the character so far is shown figure by figure`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(aStep(summary = listOf(Sheet.Row("Hit points", "12")))) }
        val expected = listOf("Hit points", "12")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick of the step's own is a card that gives its answer`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        val arcana = Creation.Choice(Option.Id("arcana"), "Arcana", "Intelligence", null, selected = false, recommended = false)
        setContent { aCreationStep(aStep(choices = listOf(arcana)), onPick = { given += it }) }
        val expected = listOf(arcana.option)

        // When
        onNodeWithText("Arcana").performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    private fun isOn() = SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On)

    private fun aStep(
        choices: List<Creation.Choice> = emptyList(),
        summary: List<Sheet.Row> = emptyList(),
        groups: List<Creation.Group> = emptyList(),
    ) = Creation(emptyList(), "Skills & spells", null, choices, summary, emptyList(), groups, null, null, emptyList(), null)
}
