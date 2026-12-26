package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.fixtures.BACK
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.HeroInTheMaking
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.makingAHero
import com.yonatankarp.reroll.ui.fixtures.theNameAsked
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The keyboard in a desktop window while a hero is made on the old road. Esc, reaching the game as a window's keys do,
// looks at every way in again from past them, and at a step that could be taken back leaves, asked first, never taking
// the step back, wherever the keyboard's focus is, and with the Menu open only puts the Menu away. A step is taken
// back with no mouse by Tab to the step's Undo or the bar's Back and Enter.
private const val TAB_STOPS = 60

@OptIn(ExperimentalTestApi::class)
class DesktopKeysWhileMakingTest {
    private val leaving = "Leave this adventure?"

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    /** Runs begun at the step [at], taken there from the old road, which the step can be taken back to. */
    private fun fromTheRoad(at: HeroInTheMaking) = object : StartRun {
        override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>) = Started.Playing(at)
    }

    private val road = aWalkOnTheOldRoad(forgiving = true).walkedTo("road")

    private val back = PlatformBack()

    private fun ComposeUiTest.begun(starts: StartRun, shown: String) {
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), starts = starts, backTakesSteps = false) } }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(shown) }
    }

    private val waysIn = RecordedView.of("creation-ways-in").creation.doors.map { it.label }

    /** Tab pressed until the control read out as [said] has the keyboard, as many times as the screen has stops. */
    private fun ComposeUiTest.tabTo(said: String) {
        repeat(TAB_STOPS) {
            if (onAllNodes(isFocused() and hasContentDescription(said)).fetchSemanticsNodes().isNotEmpty()) return
            onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
        }
        error("Tab never reached $said")
    }

    @Test
    fun `esc from past the ways in looks at them all again, asking nothing`() = inADesktopWindow {
        // Given
        begun(makingAHero("creation-ways-in"), waysIn.first())
        onNodeWithText(waysIn.first()).performClick()
        waitForIdle()
        val expected = true to false

        // When
        with(back) { pressEscInTheWindow() }
        val actual = shows(waysIn.last()) to shows(leaving)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc from past the ways in with the bar's back focused looks at them all again, asking nothing`() = inADesktopWindow {
        // Given
        begun(makingAHero("creation-ways-in"), waysIn.first())
        onNodeWithText(waysIn.first()).performClick()
        waitForIdle()
        onNodeWithContentDescription(BACK).requestFocus()
        waitForIdle()
        val expected = true to false

        // When
        with(back) { pressEscInTheWindow() }
        val actual = shows(waysIn.last()) to shows(leaving)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tab to the step's undo and enter take the step back`() = inADesktopWindow {
        // Given
        begun(fromTheRoad(HeroInTheMaking("creation-abilities", walk = road)), "Abilities")
        tabTo(UNDO_SAID)
        val expected = true

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.Enter) }
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
        val actual = shows(THE_ROAD_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tab to the bar's back and enter take the step back`() = inADesktopWindow {
        // Given
        begun(fromTheRoad(HeroInTheMaking("creation-abilities", walk = road)), "Abilities")
        tabTo(BACK)
        val expected = true

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.Enter) }
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
        val actual = shows(THE_ROAD_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc with the page holding the keyboard asks before leaving, taking nothing back`() = inADesktopWindow {
        // Given
        begun(fromTheRoad(HeroInTheMaking("creation-abilities", walk = road)), "Abilities")
        val expected = true to false

        // When
        with(back) { pressEscInTheWindow() }
        val actual = shows(leaving) to shows(THE_ROAD_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc with the bar's back focused asks before leaving, taking nothing back`() = inADesktopWindow {
        // Given
        begun(fromTheRoad(HeroInTheMaking("creation-abilities", walk = road)), "Abilities")
        onNodeWithContentDescription(BACK).requestFocus()
        waitForIdle()
        val expected = true to false

        // When
        with(back) { pressEscInTheWindow() }
        val actual = shows(leaving) to shows(THE_ROAD_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second esc after leaving the name's field asks before leaving, taking nothing back`() = inADesktopWindow {
        // Given
        begun(fromTheRoad(HeroInTheMaking("creation-name", creation = theNameAsked(), walk = road)), "Name")
        onNode(hasSetTextAction()).apply { performTextInput("Bruni") }.performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        val expected = true to false

        // When
        with(back) { pressEscInTheWindow() }
        val actual = shows(leaving) to shows(THE_ROAD_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc with the menu open puts it away, leaving nothing and taking nothing back`() = inADesktopWindow {
        // Given
        begun(fromTheRoad(HeroInTheMaking("creation-abilities", walk = road)), "Abilities")
        onNodeWithContentDescription(MENU).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BACK_TO_THE_MENU) }
        val expected = listOf(false, false, false)

        // When
        with(back) { pressEscInTheWindow() }
        val actual = listOf(shows(BACK_TO_THE_MENU), shows(leaving), shows(THE_ROAD_READS))

        // Then
        assertEquals(expected, actual)
    }
}
