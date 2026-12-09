package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.CARRYING_ON
import com.yonatankarp.reroll.ui.fixtures.CARRY_ON
import com.yonatankarp.reroll.ui.fixtures.SentUp
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCamp
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheFind
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevel
import com.yonatankarp.reroll.ui.fixtures.boundsOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.moment.ShopTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The game screen at the rule system's moments: a find's card above its choices, Tam's stall and a level's choice in
// their place, each answered through the screen's intents.
@OptIn(ExperimentalTestApi::class)
class PlayMomentsTest {
    private val chosen = mutableListOf<ChoiceGroup.Choice>()

    // The answers given, each pressed as the choice that gives it.
    private val given: List<Option.Id> get() = chosen.map(ChoiceGroup.Choice::option)

    private fun screenAt(walk: Session, wares: ShopTab = ShopTab.Buy, open: PlayScreen.Open? = null) =
        theOldRoadOn(Page.of(walk), open = open).copy(wares = wares)

    private fun ComposeUiTest.showing(screen: () -> PlayScreen) = setContent {
        BookTheme { Play(screen(), WidthClass.Desktop, SentUp(onChoose = { chosen += it }, onEndHere = {}, onPlayAgain = {}, onParty = {}, onClose = {}), onMenu = {}) }
    }

    private fun ComposeUiTest.pressOne() {
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
    }

    @Test
    fun `a find's card is drawn above its choices`() = inADesktopWindow {
        // Given
        val screen = screenAt(aWalkAtTheFind())
        showing { screen }

        // When
        val actual = boundsOf("Purse: 12 gp").bottom to boundsOf(CARRY_ON).top

        // Then
        assertTrue(actual.first < actual.second, "The card's foot was at ${actual.first} and the choice's top at ${actual.second}")
    }

    @Test
    fun `a find's choice is picked by its number key beside the card`() = inADesktopWindow {
        // Given
        showing { screenAt(aWalkAtTheFind()) }
        waitForIdle()
        val expected = listOf(CARRYING_ON)

        // When
        pressOne()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the number keys pick nothing at a stall`() = inADesktopWindow {
        // Given
        showing { screenAt(aWalkAtTamsStall()) }
        waitForIdle()
        val expected = emptyList<Option.Id>()

        // When
        pressOne()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware pressed on the page is given`() = inADesktopWindow {
        // Given
        showing { screenAt(aWalkAtTamsStall()) }
        waitForIdle()
        val expected = listOf(Option.Id("buy:srd52:item/shield"))

        // When
        onNodeWithContentDescription("Buy Shield for 10 gp").performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stall shows the tab the screen holds`() = inADesktopWindow {
        // Given
        showing { screenAt(aWalkAtTamsStall(), wares = ShopTab.Sell) }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription("Sell Scale Mail for 25 gp").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's pick pressed on the page is given`() = inADesktopWindow {
        // Given
        showing { screenAt(aWalkAtTheLevel()) }
        waitForIdle()
        val expected = listOf(Option.Id("investigation"))

        // When
        onNodeWithText("Investigation").performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick chosen from its details open over the page is given`() = inADesktopWindow {
        // Given
        val walk = aWalkAtTheLevel("level-up-spell")
        val burningHands = requireNotNull(walk.creation).choices.first { it.label == "Burning Hands" }
        showing { screenAt(walk, open = PlayScreen.Open.Details(burningHands)) }
        waitForIdle()
        val expected = listOf(burningHands.option)

        // When
        onNodeWithText("Choose Burning Hands").performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a trade the keyboard stays on the ware traded though the page has turned`() = inADesktopWindow {
        // Given
        var screen by mutableStateOf(screenAt(aWalkAtTamsStall()))
        showing { screen }
        waitForIdle()
        val expected = listOf("Buy Dagger for 2 gp")

        // When
        onNodeWithContentDescription("Buy Dagger for 2 gp").performClick()
        screen = screenAt(aWalkAtTamsStall("shop-after-buying"))
        waitForIdle()
        val actual = onNode(isFocused()).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware pressed on a stall still coming in is not given`() = inADesktopWindow {
        // Given
        var screen by mutableStateOf(screenAt(aWalkAtTheCamp()))
        showing { screen }
        waitForIdle()
        mainClock.autoAdvance = false
        val expected = emptyList<Option.Id>()

        // When
        screen = screenAt(aWalkAtTamsStall())
        mainClock.advanceTimeByFrame()
        onNodeWithContentDescription("Buy Shield for 10 gp").performClick()
        mainClock.advanceTimeByFrame()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the keyboard goes back to a pick's details button as its drawer is put away`() = inADesktopWindow {
        // Given
        val walk = aWalkAtTheLevel("level-up-spell")
        val burningHands = requireNotNull(walk.creation).choices.first { it.label == "Burning Hands" }
        var screen by mutableStateOf(screenAt(walk, open = PlayScreen.Open.Details(burningHands)))
        showing { screen }
        waitForIdle()
        val expected = listOf("Details of Burning Hands")

        // When
        screen = screenAt(walk)
        waitForIdle()
        val actual = onNode(isFocused()).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }
}
