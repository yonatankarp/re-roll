package com.yonatankarp.reroll.ui.moment

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The level's choices as recorded, a skill and a spell, drawn alone: what a pick gives, and its details.
@OptIn(ExperimentalTestApi::class)
class LevelUpTest {
    private val aSkill: Creation = RecordedView.of("level-up-skill").creation
    private val aSpell: Creation = RecordedView.of("level-up-spell").creation

    private fun ComposeUiTest.aLevel(
        creation: Creation,
        onPick: (Option.Id) -> Unit = {},
        onDetails: (Creation.Choice) -> Unit = {},
    ) = setContent { BookTheme { LevelUp(creation, WidthClass.Desktop, null, onPick, onDetails) } }

    @Test
    fun `a pick pressed gives its option`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        aLevel(aSkill, onPick = { given += it })
        val expected = listOf(Option.Id("history"))

        // When
        onNodeWithText("History").performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the level's heading and each pick's line are shown`() = inADesktopWindow {
        // Given
        aLevel(aSkill)
        val said = listOf("Level 2", "Intelligence")
        val expected = said.zip(listOf(1, 3)).toMap()

        // When
        val actual = said.associateWith { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's picks are pressed, never read out as checked or not`() = inADesktopWindow {
        // Given
        aLevel(aSkill)
        val expected = false

        // When
        val actual = SemanticsProperties.ToggleableState in onNodeWithText("Arcana").fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's words under its heading are shown`() = inADesktopWindow {
        // Given
        val intro = "Pick one more skill your studies have taught you."
        val withWords = Creation(
            aSkill.steps, aSkill.heading, intro, aSkill.choices, aSkill.summary, aSkill.doors, aSkill.groups, aSkill.steppers, aSkill.hero,
            aSkill.review, aSkill.next,
        )
        aLevel(withWords)
        val expected = 1

        // When
        val actual = onAllNodesWithText(intro).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick with more to it opens its details by its own button`() = inADesktopWindow {
        // Given
        val opened = mutableListOf<Creation.Choice>()
        aLevel(aSpell, onDetails = { opened += it })
        val expected = listOf(aSpell.choices.first { it.label == "Burning Hands" })

        // When
        onNodeWithContentDescription("Details of Burning Hands").performClick()
        val actual = opened

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick with nothing more to it has no details to open`() = inADesktopWindow {
        // Given
        aLevel(aSkill)
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription("Details", substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the keyboard goes back to a pick's details button as its details are put away`() = inADesktopWindow {
        // Given
        val burningHands = aSpell.choices.first { it.label == "Burning Hands" }
        var details by mutableStateOf<Creation.Choice?>(burningHands)
        setContent { BookTheme { LevelUp(aSpell, WidthClass.Desktop, details, {}, {}) } }
        waitForIdle()
        val expected = listOf("Details of Burning Hands")

        // When
        details = null
        waitForIdle()
        val actual = onNode(isFocused()).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase's card is read out as the ability and the score it moves together, then its number key`() = inADesktopWindow {
        // Given
        val increase = Creation.Choice(Option.Id("strength"), "+1 Strength", "16 → 17", null, selected = false, recommended = false)
        aLevel(Creation(emptyList(), "Level 4", null, listOf(increase), emptyList(), emptyList(), emptyList(), null, null, emptyList(), null))
        val expected = listOf("+1 Strength", "16 → 17", "1")

        // When
        val actual = onNodeWithText("+1 Strength").fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase's score is drawn in the same small print as a feat's line`() = inADesktopWindow {
        // Given
        val feat = Creation.Choice(Option.Id("alert"), "Alert", "In play", null, selected = false, recommended = false)
        val increase = Creation.Choice(Option.Id("strength"), "+1 Strength", "16 → 17", null, selected = false, recommended = false)
        aLevel(Creation(emptyList(), "Level 4", null, listOf(feat, increase), emptyList(), emptyList(), emptyList(), null, null, emptyList(), null))
        val expected = inkOf("In play")

        // When
        val actual = inkOf("16 → 17")

        // Then
        assertEquals(expected, actual)
    }

    // The colour [text] is drawn in.
    private fun ComposeUiTest.inkOf(text: String): Color {
        val laid = mutableListOf<TextLayoutResult>()
        val _ = onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(laid)
        return laid.single().layoutInput.style.color
    }
}
