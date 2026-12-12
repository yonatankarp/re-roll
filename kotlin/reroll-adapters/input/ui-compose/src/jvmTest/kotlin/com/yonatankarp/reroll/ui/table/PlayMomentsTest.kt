package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.CARRYING_ON
import com.yonatankarp.reroll.ui.fixtures.CARRY_ON
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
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
import com.yonatankarp.reroll.ui.moment.UNDO_TRADE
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
    fun `a trade the run can take back is told at the stall with undo, and one it cannot without`() = inADesktopWindow {
        // Given
        val traded = PlayScreen.Note.Traded(BOUGHT_A_DAGGER)
        var undoable by mutableStateOf(true)
        showing { screenAt(aWalkAtTamsStall("shop-after-buying")).let { it.copy(run = PlayScreen.Run.Playing(requireNotNull(it.page).copy(undoable = undoable)), note = traded) } }
        val expected = listOf(1, 0)

        // When
        val withUndo = onAllNodesWithContentDescription("$UNDO_TRADE: $BOUGHT_A_DAGGER").fetchSemanticsNodes().size
        undoable = false
        waitForIdle()
        val actual = listOf(withUndo, onAllNodesWithContentDescription("$UNDO_TRADE: $BOUGHT_A_DAGGER").fetchSemanticsNodes().size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trade the run cannot take back is still told at the stall`() = inADesktopWindow {
        // Given
        val traded = PlayScreen.Note.Traded(BOUGHT_A_DAGGER)
        showing { screenAt(aWalkAtTamsStall("shop-after-buying")).copy(note = traded) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(BOUGHT_A_DAGGER).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `undo at the stall takes the trade back`() = inADesktopWindow {
        // Given
        var undone = 0
        val traded = screenAt(aWalkAtTamsStall("shop-after-buying")).let {
            it.copy(run = PlayScreen.Run.Playing(requireNotNull(it.page).copy(undoable = true)), note = PlayScreen.Note.Traded(BOUGHT_A_DAGGER))
        }
        setContent {
            BookTheme {
                Play(traded, WidthClass.Desktop, SentUp(onChoose = { chosen += it }, onEndHere = {}, onPlayAgain = {}, onParty = {}, onClose = {}, onUndo = { undone += 1 }), onMenu = {})
            }
        }
        val expected = 1

        // When
        onNodeWithContentDescription("$UNDO_TRADE: $BOUGHT_A_DAGGER").performClick()
        waitForIdle()
        val actual = undone

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware's number key at a stall gives the ware`() = inADesktopWindow {
        // Given
        showing { screenAt(aWalkAtTamsStall()) }
        waitForIdle()
        val expected = listOf(Option.Id("buy:srd52:item/dagger"))

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Two) }
        waitForIdle()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the platform's back at a stall leaves the stall`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        val stall = screenAt(aWalkAtTamsStall())
        setContent {
            back.watched {
                BookTheme { Play(stall, WidthClass.Desktop, SentUp(onChoose = { chosen += it }, onEndHere = {}, onPlayAgain = {}, onParty = {}, onClose = {}), onMenu = {}) }
            }
        }
        waitForIdle()
        val expected = listOf(checkNotNull(stall.page?.shop).leave)

        // When
        with(back) { pressBack() }
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stall gives way while the party's sheets are open over it`() = inADesktopWindow {
        // Given
        showing { screenAt(aWalkAtTamsStall(), open = PlayScreen.Open.Party) }
        waitForIdle()
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription("Buy Dagger for 2 gp").fetchSemanticsNodes().size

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
        onNodeWithContentDescription("Buy Shield for 10 gp").performScrollTo().performClick()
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
    fun `a pick chosen from details opened on a level still coming in is not given`() = inADesktopWindow {
        // Given
        val spell = aWalkAtTheLevel("level-up-spell")
        val burningHands = requireNotNull(spell.creation).choices.first { it.label == "Burning Hands" }
        var screen by mutableStateOf(screenAt(aWalkAtTheLevel()))
        showing { screen }
        waitForIdle()
        mainClock.autoAdvance = false
        val expected = emptyList<Option.Id>() to true

        // When: the spell's page comes, its details are opened a frame later, and Choose is touched once it is in view.
        screen = screenAt(spell)
        val turned = mainClock.currentTime
        mainClock.advanceTimeByFrame()
        screen = screenAt(spell, open = PlayScreen.Open.Details(burningHands))
        while (!inView(CHOOSE_BURNING_HANDS) && mainClock.currentTime - turned < TURN_MILLIS) mainClock.advanceTimeByFrame()
        val stillComingIn = mainClock.currentTime - turned < TURN_MILLIS
        onNodeWithText(CHOOSE_BURNING_HANDS).performTouchInput { click(Offset(TOUCHED_IN, height / 2f)) }
        repeat(FRAMES_AFTER) { mainClock.advanceTimeByFrame() }
        val actual = given to stillComingIn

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

    // Whether the button reading [label] is laid out with room, its left edge inside the desktop's window.
    private fun ComposeUiTest.inView(label: String): Boolean =
        onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() &&
            onNodeWithText(label).getUnclippedBoundsInRoot().let { it.right > it.left && it.left < DESKTOP_WIDTH }

    private companion object {
        /** A trade as the rule system told it. */
        const val BOUGHT_A_DAGGER = "Corin Vale buys Dagger for 2 gp."

        /** How far inside its left edge a button is touched, in pixels. */
        const val TOUCHED_IN = 4f

        /** Frames let pass after a press for whatever it sends up to arrive. */
        const val FRAMES_AFTER = 5

        const val CHOOSE_BURNING_HANDS = "Choose Burning Hands"

        /** The desktop window's width. */
        val DESKTOP_WIDTH = 1280.dp
    }
}
