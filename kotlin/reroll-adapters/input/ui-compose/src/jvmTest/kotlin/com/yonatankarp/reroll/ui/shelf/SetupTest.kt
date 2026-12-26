package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.fixtures.BACK
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.DND_DIFFICULTY
import com.yonatankarp.reroll.ui.fixtures.DND_LEVEL_UP_HP
import com.yonatankarp.reroll.ui.fixtures.NO_ATTIC
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_PAINTING
import com.yonatankarp.reroll.ui.fixtures.OMENS
import com.yonatankarp.reroll.ui.fixtures.OPENING_THE_BOOK
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.covers
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SetupTest {
    private val steady = Option.Id("steady")
    private val swift = Option.Id("swift")
    private val none = Option.Id("none")
    private val some = Option.Id("some")
    private val paceAndOmens = SetupScreen.Offer.Settings(listOf(PACE, OMENS), mapOf(PACE.id to steady, OMENS.id to none))

    @Test
    fun `the setup shows the adventures title its levels and its blurb`() = inADesktopWindow {
        // Given
        setContent { aSetup(SetupScreen(cardOf(THE_LIGHTHOUSE))) }
        val expected = listOf("The Lighthouse at Gull Point", "Levels 1-3", "The lamp has gone dark.")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the setup shows the cover once it is read`() = inADesktopWindow {
        // Given
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), OLD_ROAD_PAINTING, paceAndOmens)) }
        val expected = 1

        // When
        val actual = covers()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each setting is headed by its name over its options numbered across the settings with the one chosen selected`() = inADesktopWindow {
        // Given
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = paceAndOmens)) }
        val expected = listOf("Pace", "Omens") to listOf("Slow, 1" to false, "Steady, 2" to true, "Swift, 3" to false, "None, 4" to true, "Some, 5" to false)

        // When
        val headings = listOf("Pace", "Omens").filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }
        val actual = headings to onAllNodes(isSelectable()).fetchSemanticsNodes().map {
            it.config[SemanticsProperties.Text].joinToString { said -> said.text } to it.config[SemanticsProperties.Selected]
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing an option sends up the setting it is of and the option`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Pair<SystemSetting.Id, Option.Id>>()
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = paceAndOmens), onChoose = { setting, option -> chosen += setting to option }) }
        val expected = listOf(PACE.id to swift, OMENS.id to some)

        // When
        onNodeWithText("Swift").performClick()
        onNodeWithText("Some").performClick()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `begin sends up the options chosen`() = inADesktopWindow {
        // Given
        val begun = mutableListOf<Map<SystemSetting.Id, Option.Id>>()
        val offer = paceAndOmens.copy(chosen = mapOf(PACE.id to swift, OMENS.id to none))
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = offer), onBegin = { begun += it }) }
        val expected = listOf(mapOf(PACE.id to swift, OMENS.id to none))

        // When
        onNodeWithText(BEGIN).performClick()
        val actual = begun

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure with no settings shows itself and begin alone`() = inADesktopWindow {
        // Given
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = SetupScreen.Offer.Settings(emptyList(), emptyMap()))) }
        val expected = listOf(1, 0)

        // When
        val actual = listOf(onAllNodesWithText(BEGIN).fetchSemanticsNodes().size, onAllNodes(isSelectable()).fetchSemanticsNodes().size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the adventure is opening there is nothing yet to begin`() = inADesktopWindow {
        // Given
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD))) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(BEGIN).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be played says so and offers nothing to begin`() = inADesktopWindow {
        // Given
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = SetupScreen.Offer.Refused(Notice(CANNOT_BE_PLAYED, listOf(NO_ATTIC))))) }
        val expected = listOf(1, 0)

        // When
        val actual = listOf(CANNOT_BE_PLAYED, BEGIN).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back sends the player up the way they came`() = inADesktopWindow {
        // Given
        var backs = 0
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = paceAndOmens), onBack = { backs++ }) }
        val expected = 1

        // When
        onNodeWithText(BACK).performClick()
        val actual = backs

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a settings options stand one above the other`() = onAPhone {
        // Given
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = paceAndOmens), WidthClass.Phone) }
        val expected = listOf(true, true)

        // When
        val (slow, steady, swift) = listOf("Slow", "Steady", "Swift").map { boundsOf(it) }
        val actual = listOf(steady.top >= slow.bottom, swift.top >= steady.bottom)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop a settings options stand side by side`() = inADesktopWindow {
        // Given
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = paceAndOmens), WidthClass.Desktop) }
        val expected = listOf(true, true)

        // When
        val (slow, steady, swift) = listOf("Slow", "Steady", "Swift").map { boundsOf(it) }
        val actual = listOf(steady.top == slow.top && steady.left >= slow.right, swift.top == slow.top && swift.left >= steady.right)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the setup says it is opening the book when the reader is free`() = inADesktopWindow {
        // Given
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD))) }
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText(OPENING_THE_BOOK).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules' hit points at level up are listed under their name after the difficulty, numbered on from it`() = inADesktopWindow {
        // Given
        val offer = SetupScreen.Offer.Settings(listOf(DND_DIFFICULTY, DND_LEVEL_UP_HP), mapOf(DND_DIFFICULTY.id to DND_DIFFICULTY.default, DND_LEVEL_UP_HP.id to DND_LEVEL_UP_HP.default))
        setContent { aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = offer)) }
        val expected = listOf(
            "Story, 1" to false, "Normal, 2" to true, "Hard, 3" to false, "Average, 4" to true, "Roll, 5" to false, "Ask each time, 6" to false,
        )

        // When
        val actual = onAllNodes(isSelectable()).fetchSemanticsNodes().map {
            it.config[SemanticsProperties.Text].joinToString { said -> said.text } to it.config[SemanticsProperties.Selected]
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking each time is chosen by its tile and begun with`() = inADesktopWindow {
        // Given
        val begun = mutableListOf<Map<SystemSetting.Id, Option.Id>>()
        var offer by mutableStateOf(SetupScreen.Offer.Settings(listOf(DND_DIFFICULTY, DND_LEVEL_UP_HP), mapOf(DND_DIFFICULTY.id to DND_DIFFICULTY.default, DND_LEVEL_UP_HP.id to DND_LEVEL_UP_HP.default)))
        setContent {
            aSetup(SetupScreen(cardOf(THE_OLD_ROAD), offer = offer), onChoose = { setting, option -> offer = offer.copy(chosen = offer.chosen + (setting to option)) }, onBegin = { begun += it })
        }
        val expected = listOf(mapOf(DND_DIFFICULTY.id to Option.Id("normal"), DND_LEVEL_UP_HP.id to Option.Id("ask")))

        // When
        onNodeWithText("Ask each time").performClick()
        onNodeWithText(BEGIN).performClick()
        val actual = begun

        // Then
        assertEquals(expected, actual)
    }

    @Composable
    private fun aSetup(
        screen: SetupScreen,
        width: WidthClass = WidthClass.Desktop,
        onChoose: (SystemSetting.Id, Option.Id) -> Unit = { _, _ -> },
        onBegin: (Map<SystemSetting.Id, Option.Id>) -> Unit = {},
        onBack: () -> Unit = {},
    ) = BookTheme { Setup(screen, width, onChoose, onBegin, onBack) }

    private fun ComposeUiTest.boundsOf(option: String): DpRect = onNodeWithText(option).getUnclippedBoundsInRoot()
}
