package com.yonatankarp.reroll.ui.creation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.HeroInTheMaking
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero's picks at a new level, which make no hero: taken as the page's own choices, though drawn as cards with no
// numbers, the goblin ambush's two of them coming one after the other under the same heading.
@OptIn(ExperimentalTestApi::class)
class NewLevelOnThePageTest {
    private fun theStep(at: String) = theOldRoadOn(Page.of(HeroInTheMaking(at)))

    @Test
    fun `the page of a new level keeps the choices its session lists`() {
        // Given
        val session = HeroInTheMaking("level-up-skill")
        val expected = session.choices

        // When
        val actual = Page.of(session).choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the page of a step making a hero leaves its choices to the step`() {
        // Given
        val expected = emptyList<ChoiceGroup>()

        // When
        val actual = Page.of(HeroInTheMaking("creation-species")).choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no number key picks a new level's picks, which are drawn as cards with no numbers`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theStep("level-up-skill"), onChoose = { chosen += it.option }) }
        waitForIdle()
        val expected = emptyList<Option.Id>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new level's pick pressed is chosen as the page's choices are, not given as a step of making a hero`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        val given = mutableListOf<Option.Id>()
        setContent { aPlay(theStep("level-up-skill"), onChoose = { chosen += it.option }, onPick = { given += it }) }
        waitForIdle()
        val expected = listOf(Option.Id("history")) to emptyList<Option.Id>()

        // When
        onNodeWithText("History", substring = true).performClick()
        val actual = chosen.toList() to given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick pressed on the next level's step while it still comes in is not taken`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        var screen by mutableStateOf(theStep("level-up-skill"))
        setContent { aPlay(screen, onChoose = { chosen += it.option }) }
        waitForIdle()
        mainClock.autoAdvance = false
        val expected = emptyList<Option.Id>()

        // When
        screen = theStep("level-up-spell")
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        onNodeWithText("Burning Hands", substring = true).performClick()
        mainClock.advanceTimeByFrame()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }
}
