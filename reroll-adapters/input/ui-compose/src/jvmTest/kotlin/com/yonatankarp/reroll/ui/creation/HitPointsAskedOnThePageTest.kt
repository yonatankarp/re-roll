package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.HeroInTheMaking
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The level's Hit Points asked where the run asks each time, as the goblin ambush's wizard is asked them at level 2:
// the average and the roll drawn as the level's tiles, each taken by its number key or by a press, naming no key on a
// phone.
@OptIn(ExperimentalTestApi::class)
class HitPointsAskedOnThePageTest {
    private val theStep get() = theOldRoadOn(Page.of(HeroInTheMaking("level-up-hit-points")))

    private fun ComposeUiTest.keys(key: Key) {
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    @Test
    fun `the two ways are drawn as the level's tiles under its heading and the system's words, each with its line`() = inADesktopWindow {
        // Given
        setContent { aPlay(theStep) }
        val expected = listOf("Level 2", "Hit Points at level up.", "Take the average (6)", "Wizard · the same every time", "Roll the Hit Die", "Wizard · d6 + Constitution")

        // When
        val actual = expected.filter { onAllNodesWithText(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the number keys take the way their seals show, the average first and the roll second`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theStep, onChoose = { chosen += it.option }) }
        waitForIdle()
        val expected = listOf(Option.Id("roll"), Option.Id("average"))

        // When
        keys(Key.Two)
        keys(Key.One)
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a way pressed is chosen as the page's choices are`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theStep, onChoose = { chosen += it.option }) }
        waitForIdle()
        val expected = listOf(Option.Id("roll"))

        // When
        onNodeWithText("Roll the Hit Die").performClick()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a way is taken by a touch, and no key is named beside the tiles`() = onAPhone {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theStep, onChoose = { chosen += it.option }) }
        waitForIdle()
        val expected = listOf(Option.Id("average")) to 0

        // When
        onNodeWithText("Take the average (6)").performClick()
        val named = listOf("move", "choose", "Esc", "Enter", "Return").sumOf { onAllNodesWithText(it, useUnmergedTree = true).fetchSemanticsNodes().size }
        val actual = chosen.toList() to named

        // Then
        assertEquals(expected, actual)
    }
}
