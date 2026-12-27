package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.input.ImeAction
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.NEXT
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aCreationStep
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theNameAsked
import kotlin.test.Test
import kotlin.test.assertEquals

// The controls of a step of building a hero, as the goblin ambush recorded an elf wizard's: the scores' steppers and
// the way they are set, the pick opened under its row, the name typed, and Undo beside the heading.
@OptIn(ExperimentalTestApi::class)
class StepControlsTest {
    private val theAbilities = RecordedView.of("creation-abilities").creation
    private val theClass = RecordedView.of("creation-class").creation
    private val strengthRaised = Option.Id("scores:str=10,dex=13,con=14,int=15,wis=12,cha=8")

    private fun pressed(label: String) = hasText(label) and hasClickAction()

    @Test
    fun `the right arrow on a score's row raises it`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theAbilities, onPick = { given += it }) }
        val expected = listOf(strengthRaised)

        // When
        onNodeWithContentDescription("$RAISE Strength").performScrollTo().requestFocus().performKeyInput { pressKey(Key.DirectionRight) }
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the left arrow on a score at the foot of its range gives nothing`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theAbilities, onPick = { given += it }) }
        val expected = emptyList<Option.Id>()

        // When
        onNodeWithContentDescription("$RAISE Strength").performScrollTo().requestFocus().performKeyInput { pressKey(Key.DirectionLeft) }
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the way the scores are set is read out as the one selected among its segments`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theAbilities) }
        val ways = theAbilities.groups.first().choices
        val expected = ways.map { it.selected }

        // When
        val actual = ways.map { onNode(pressed(it.label)).fetchSemanticsNode().config[SemanticsProperties.Selected] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another way of setting the scores pressed gives its answer`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theAbilities, onPick = { given += it }) }
        val other = theAbilities.groups.first().choices.first { !it.selected }
        val expected = listOf(other.option)

        // When
        onNode(pressed(other.label)).performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the way the scores are set already, pressed again, gives nothing`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theAbilities, onPick = { given += it }) }
        val chosen = theAbilities.groups.first().choices.first { it.selected }
        val expected = emptyList<Option.Id>()

        // When
        onNode(pressed(chosen.label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pick the hero has is opened under its row with its words and the way on`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theClass) }
        val fighter = theClass.groups.first().choices.first { it.selected }
        val expected = listOf(requireNotNull(fighter.summary), requireNotNull(theClass.next).label)

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the way on, drawn under the pick opened, gives its answer`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theClass, onPick = { given += it }) }
        val expected = listOf(NEXT)

        // When
        onNodeWithText(requireNotNull(theClass.next).label).performScrollTo().performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name typed and given by return is sent up alone`() = inADesktopWindow {
        // Given
        val named = mutableListOf<Pair<String, Option.Id?>>()
        setContent { aCreationStep(theNameAsked(), onName = { text, then -> named += text to then }) }
        val expected = listOf("Bruni" to null)

        // When
        onNode(hasSetText()).performScrollTo().apply {
            performTextClearance()
            performTextInput("Bruni")
        }
            .performKeyInput { pressKey(Key.Enter) }
        val actual = named.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a phone keyboard's done gives the name typed once`() = inADesktopWindow {
        // Given
        val named = mutableListOf<Pair<String, Option.Id?>>()
        setContent { aCreationStep(theNameAsked(), onName = { text, then -> named += text to then }) }
        val expected = listOf("Bruni" to null)

        // When
        onNode(hasImeAction(ImeAction.Done)).performScrollTo().apply {
            performTextClearance()
            performTextInput("Bruni")
        }.performImeAction()
        val actual = named.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the way on from the name step gives the name typed before it`() = inADesktopWindow {
        // Given
        val named = mutableListOf<Pair<String, Option.Id?>>()
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theNameAsked(), onPick = { given += it }, onName = { text, then -> named += text to then }) }
        val expected = listOf("Bruni" to NEXT) to emptyList<Option.Id>()

        // When
        onNode(hasSetText()).performScrollTo().apply {
            performTextClearance()
            performTextInput("Bruni")
        }
        onNodeWithText(requireNotNull(theNameAsked().next).label).performScrollTo().performClick()
        val actual = named.toList() to given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emoji typed across the limit of a name is left out rather than cut in half`() = inADesktopWindow {
        // Given
        val named = mutableListOf<String>()
        val asked = theNameAsked()
        val letters = "B".repeat(requireNotNull(asked.name).text.maxLength - 1)
        setContent { aCreationStep(asked, onName = { text, _ -> named += text }) }
        val expected = listOf(letters)

        // When
        onNode(hasSetText()).performScrollTo().apply {
            performTextClearance()
            performTextInput("$letters\uD83D\uDE00")
        }
            .performKeyInput { pressKey(Key.Enter) }
        val actual = named.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name is typed no longer than the step allows`() = inADesktopWindow {
        // Given
        val named = mutableListOf<String>()
        val asked = theNameAsked()
        setContent { aCreationStep(asked, onName = { text, _ -> named += text }) }
        val expected = listOf("B".repeat(requireNotNull(asked.name).text.maxLength))

        // When
        onNode(hasSetText()).performScrollTo().apply {
            performTextClearance()
            performTextInput("B".repeat(60))
        }
            .performKeyInput { pressKey(Key.Enter) }
        val actual = named.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `undo beside the heading takes back the last step where it can`() = inADesktopWindow {
        // Given
        var undone = 0
        setContent { aCreationStep(theClass, undoable = true, onUndo = { undone++ }) }
        val expected = 1

        // When
        onNodeWithContentDescription(UNDO_SAID).performClick()
        val actual = undone

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `undo beside the heading is read out as not pressable where nothing can be taken back`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theClass, undoable = false) }
        val expected = true

        // When
        val actual = SemanticsProperties.Disabled in onNodeWithContentDescription(UNDO_SAID).fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    private fun hasSetText() = SemanticsMatcher.keyIsDefined(SemanticsActions.SetText)
}
