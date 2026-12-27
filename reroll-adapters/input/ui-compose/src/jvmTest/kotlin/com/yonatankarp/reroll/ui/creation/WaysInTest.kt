package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.BUILD
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aCreationStep
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// The ways in to making a hero, as the goblin ambush recorded them at the start: three doors, the ready heroes behind
// one, a question behind another, and building one yourself at once.
@OptIn(ExperimentalTestApi::class)
class WaysInTest {
    private val theWaysIn = RecordedView.of("creation-ways-in").creation
    private val theReadyHeroes = theWaysIn.doors[0]
    private val theQuestion = theWaysIn.doors[1]
    private val upClose = theQuestion.question!!.answers[0]

    @Test
    fun `every way in is shown with what it says of itself`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theWaysIn) }
        val expected = theWaysIn.doors.flatMap { listOf(it.label, it.summary) }

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the way in that answers at once gives its answer`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theWaysIn, onPick = { given += it }) }
        val expected = listOf(BUILD)

        // When
        onNodeWithText("Build it myself").performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a way in with picks behind it is opened, answering nothing`() = onAPhone {
        // Given
        val looked = mutableListOf<Making>()
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theWaysIn, width = WidthClass.Phone, onPick = { given += it }, onLook = { looked += it }) }
        val expected = listOf(Making.Through(theReadyHeroes)) to emptyList<Option.Id>()

        // When
        onNodeWithText("Pick a ready hero").performClick()
        val actual = looked.toList() to given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ready heroes show each one's own line, and not the decision's plain names for them`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theWaysIn, Making.Through(theReadyHeroes)) }
        val expected = listOf(true, false)

        // When
        val actual = listOf("Dara Wynn · Level 1 · Acolyte", "Ready hero: Barbarian").map { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero pressed gives its answer`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theWaysIn, Making.Through(theReadyHeroes), onPick = { given += it }) }
        val expected = listOf(Option.Id("ready:srd52:class/bard"))

        // When
        onNodeWithText("Velis Ashsong").performScrollTo().performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero's details are asked for by its own button`() = inADesktopWindow {
        // Given
        val asked = mutableListOf<Creation.Choice>()
        setContent { aCreationStep(theWaysIn, Making.Through(theReadyHeroes), onDetails = { asked += it }) }
        val expected = listOf(theReadyHeroes.choices[1])

        // When
        onNodeWithContentDescription("Details of Human Fighter").performClick()
        val actual = asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero with nothing more to it has no details`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theWaysIn, Making.Through(theReadyHeroes)) }
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription("Details of Grenna Stormhide").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the question asked behind a way in shows its prompt and every answer`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theWaysIn, Making.Through(theQuestion)) }
        val expected = listOf(theQuestion.question!!.prompt) + theQuestion.question!!.answers.flatMap { listOf(it.label, it.summary) }

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer to the question leads to its heroes, answering nothing`() = inADesktopWindow {
        // Given
        val looked = mutableListOf<Making>()
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theWaysIn, Making.Through(theQuestion), onPick = { given += it }, onLook = { looked += it }) }
        val expected = listOf(Making.ByAnswer(theQuestion, upClose)) to emptyList<Option.Id>()

        // When
        onNodeWithText("Up close").performClick()
        val actual = looked.toList() to given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heroes for an answer are headed by it, the one that suits it best first`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theWaysIn, Making.ByAnswer(theQuestion, upClose)) }
        val expected = listOf("Up close$FOR_YOU", "Bruni Ironhold", "Grenna Stormhide", "Tamsin Hale")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero for an answer pressed gives its answer`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aCreationStep(theWaysIn, Making.ByAnswer(theQuestion, upClose), onPick = { given += it }) }
        val expected = listOf(Option.Id("ready:srd52:class/fighter"))

        // When
        onNodeWithText("Bruni Ironhold").performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside the heroes for an answer another answer leads to its own heroes`() = inADesktopWindow {
        // Given
        val looked = mutableListOf<Making>()
        setContent { aCreationStep(theWaysIn, Making.ByAnswer(theQuestion, upClose), onLook = { looked += it }) }
        val fromAfar = theQuestion.question!!.answers[1]
        val expected = listOf(Making.ByAnswer(theQuestion, fromAfar))

        // When
        onNodeWithText(fromAfar.label).performClick()
        val actual = looked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside the heroes for an answer that answer is read out as the one chosen`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theWaysIn, Making.ByAnswer(theQuestion, upClose)) }
        val expected = listOf(true) + List(theQuestion.question!!.answers.size - 1) { false }

        // When
        val actual = theQuestion.question!!.answers.map { answer ->
            onNode(hasText(answer.label) and hasClickAction(), useUnmergedTree = false).fetchSemanticsNode().config[SemanticsProperties.Selected]
        }

        // Then
        assertEquals(expected, actual)
    }
}
