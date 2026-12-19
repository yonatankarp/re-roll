package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aCreationStep
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals

// The tiles of making a hero, as the goblin ambush recorded them, each drawn with the picture the rule system names for
// it, and drawn as before where it names none, as a rule system with no pictures leaves them.
@OptIn(ExperimentalTestApi::class)
class TilePicturesTest {
    private val theWaysIn = RecordedView.of("creation-ways-in").creation
    private val theQuestion = theWaysIn.doors[1]
    private val theSpecies = RecordedView.of("creation-species").creation
    private val theBackgrounds = RecordedView.of("creation-background").creation

    private fun ComposeUiTest.pictures() = onAllNodes(hasTestTag(TILE_PICTURE), useUnmergedTree = true).fetchSemanticsNodes()

    /** The ways in as recorded, but with no way pictured. */
    private fun unpictured(creation: Creation) = Creation(
        creation.steps, creation.heading, creation.intro, creation.choices, creation.summary,
        creation.doors.map { Creation.Door(it.label, it.summary, it.answer, it.choices, it.question) },
        creation.groups, creation.steppers, creation.hero, creation.review, creation.next, creation.name,
    )

    @Test
    fun `every way in is drawn with its picture`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theWaysIn) }
        val expected = theWaysIn.doors.size

        // When
        val actual = pictures().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a way in the rule system does not picture is drawn without a picture`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(unpictured(theWaysIn)) }
        val expected = 0

        // When
        val actual = pictures().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every answer to the question is drawn with its picture`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theWaysIn, Making.Through(theQuestion)) }
        val expected = theQuestion.question!!.answers.size

        // When
        val actual = pictures().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every species is drawn on its tile with its picture`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theSpecies) }
        val expected = theSpecies.groups.single().choices.size

        // When
        val actual = pictures().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick the rule system does not picture is drawn without a picture`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theBackgrounds) }
        val expected = 0

        // When
        val actual = pictures().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tile's picture is read out as nothing, its name being read already`() = inADesktopWindow {
        // Given
        setContent { aCreationStep(theSpecies) }
        val expected = 0

        // When
        val actual = pictures().count { SemanticsProperties.ContentDescription in it.config }

        // Then
        assertEquals(expected, actual)
    }
}
