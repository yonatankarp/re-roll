package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.fixtures.DND_DIFFICULTY
import com.yonatankarp.reroll.ui.fixtures.DND_LEVEL_UP_HP
import com.yonatankarp.reroll.ui.fixtures.OMENS
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The setup's options by keyboard: the old road's pace and omens, numbered across both settings.
@OptIn(ExperimentalTestApi::class)
class SetupKeysTest {
    private val steady = Option.Id("steady")
    private val swift = Option.Id("swift")
    private val none = Option.Id("none")
    private val some = Option.Id("some")
    private val paceAndOmens = SetupScreen.Offer.Settings(listOf(PACE, OMENS), mapOf(PACE.id to steady, OMENS.id to none))

    private fun ComposeUiTest.theSetup(chosen: MutableList<Pair<SystemSetting.Id, Option.Id>> = mutableListOf()) = setContent {
        BookTheme { Setup(SetupScreen(cardOf(THE_OLD_ROAD), offer = paceAndOmens), WidthClass.Desktop, { setting, option -> chosen += setting to option }, {}, {}) }
    }

    private fun ComposeUiTest.keys(key: Key) {
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    @Test
    fun `the hit points at level up are chosen by the number keys after the difficulty's`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Pair<SystemSetting.Id, Option.Id>>()
        val offer = SetupScreen.Offer.Settings(listOf(DND_DIFFICULTY, DND_LEVEL_UP_HP), mapOf(DND_DIFFICULTY.id to DND_DIFFICULTY.default, DND_LEVEL_UP_HP.id to DND_LEVEL_UP_HP.default))
        setContent { BookTheme { Setup(SetupScreen(cardOf(THE_OLD_ROAD), offer = offer), WidthClass.Desktop, { setting, option -> chosen += setting to option }, {}, {}) } }
        val expected = listOf(DND_LEVEL_UP_HP.id to Option.Id("ask"), DND_LEVEL_UP_HP.id to Option.Id("roll"), DND_DIFFICULTY.id to Option.Id("hard"))

        // When
        keys(Key.Six)
        keys(Key.Five)
        keys(Key.Three)
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option's number key chooses it in its setting`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Pair<SystemSetting.Id, Option.Id>>()
        theSetup(chosen)
        val expected = listOf(PACE.id to swift, OMENS.id to some)

        // When
        keys(Key.Three)
        keys(Key.Five)
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number key past the last option chooses nothing`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Pair<SystemSetting.Id, Option.Id>>()
        theSetup(chosen)
        val expected = emptyList<Pair<SystemSetting.Id, Option.Id>>()

        // When
        keys(Key.Six)
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the right arrow moves the keyboard's focus to the next option of the setting`() = inADesktopWindow {
        // Given
        theSetup()
        onNodeWithText("Slow", substring = true).requestFocus()
        val expected = true

        // When
        keys(Key.DirectionRight)
        val actual = onNodeWithText("Steady", substring = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each setting's options are a group read out by the setting's name`() = inADesktopWindow {
        // Given
        theSetup()
        val expected = listOf(1, 1)

        // When
        val actual = listOf(PACE.label, OMENS.label).map { onAllNodes(hasContentDescription(it)).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }
}
