package com.yonatankarp.reroll.ui.creation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.HeroInTheMaking
import com.yonatankarp.reroll.ui.fixtures.LEAVE
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.SentUp
import com.yonatankarp.reroll.ui.fixtures.UNDO
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theNameAsked
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.Play
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test
import kotlin.test.assertEquals

// The keyboard on the game screen while a hero is made: Esc from past the ways in, Esc at a later step leaving without
// taking it back, and the name step's field, which keeps its keys for typing.
@OptIn(ExperimentalTestApi::class)
class StepKeysOnThePageTest {
    private val readyHeroes = RecordedView.of("creation-ways-in").creation.doors.first()

    private fun pastTheWaysIn(open: PlayScreen.Open? = null) =
        theOldRoadOn(Page.of(HeroInTheMaking("creation-ways-in")), open = open).copy(making = Making.Through(readyHeroes))

    private val theNameStep = theOldRoadOn(Page.of(HeroInTheMaking("creation-name", creation = theNameAsked())))

    @Test
    fun `esc from past the ways in looks at every way in again`() = inADesktopWindow {
        // Given
        val looked = mutableListOf<Making>()
        setContent { BookTheme { Play(pastTheWaysIn(), WidthClass.Desktop, sentUp(onLook = { looked += it }), {}) } }
        waitForIdle()
        val expected = listOf<Making>(Making.AllWaysIn)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        val actual = looked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc from past the ways in looks at nothing while the menu is open over the page`() = inADesktopWindow {
        // Given
        val looked = mutableListOf<Making>()
        setContent { BookTheme { Play(pastTheWaysIn(PlayScreen.Open.Menu), WidthClass.Desktop, sentUp(onLook = { looked += it }), {}) } }
        waitForIdle()
        val expected = emptyList<Making>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        val actual = looked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc at a later step that could be taken back leaves, taking nothing back`() = inADesktopWindow {
        // Given
        val left = mutableListOf<String>()
        val undone = mutableListOf<String>()
        val atTheAbilities = HeroInTheMaking("creation-abilities", walk = aWalkOnTheOldRoad(forgiving = true).walkedTo("road"))
        setContent {
            BookTheme { Play(theOldRoadOn(Page.of(atTheAbilities)), WidthClass.Desktop, sentUp(onUndo = { undone += UNDO }), {}, onLeave = { left += LEAVE }) }
        }
        waitForIdle()
        val expected = listOf(LEAVE) to emptyList<String>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        val actual = left.toList() to undone.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc at a later step leaves nothing while the menu is open over the page`() = inADesktopWindow {
        // Given
        val left = mutableListOf<String>()
        val withTheMenuOpen = theOldRoadOn(Page.of(HeroInTheMaking("creation-abilities")), open = PlayScreen.Open.Menu)
        setContent { BookTheme { Play(withTheMenuOpen, WidthClass.Desktop, sentUp(), {}, onLeave = { left += LEAVE }) } }
        waitForIdle()
        val expected = emptyList<String>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        val actual = left.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc on the story's page, no hero being made, is left to the platform's back`() = inADesktopWindow {
        // Given
        val left = mutableListOf<String>()
        setContent { BookTheme { Play(theOldRoadAt("road"), WidthClass.Desktop, sentUp(), {}, onLeave = { left += LEAVE }) } }
        waitForIdle()
        val expected = emptyList<String>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        val actual = left.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number key pressed in the name picks nothing, the name typed given by return`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        val named = mutableListOf<String>()
        var screen by mutableStateOf(theNameStep)
        val typing = sentUp(onPick = { given += it }, onName = { text, _ -> named += text }, onType = { screen = screen.copy(typed = it) })
        setContent { BookTheme { Play(screen, WidthClass.Desktop, typing, {}) } }
        waitForIdle()
        val expected = emptyList<Option.Id>() to listOf("Bruni 3")

        // When
        onNode(hasSetTextAction()).apply {
            performTextClearance()
            performTextInput("Bruni 3")
        }.performKeyInput { pressKey(Key.Three) }
        onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Enter) }
        val actual = given.toList() to named.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc in the name leaves the field without giving it or leaving the step`() = inADesktopWindow {
        // Given
        val looked = mutableListOf<Making>()
        val named = mutableListOf<String>()
        setContent {
            BookTheme { Play(theNameStep, WidthClass.Desktop, sentUp(onLook = { looked += it }, onName = { text, _ -> named += text }), {}) }
        }
        waitForIdle()
        val expected = emptyList<Making>() to emptyList<String>()

        // When
        onNode(hasSetTextAction()).apply {
            performTextClearance()
            performTextInput("Bruni")
        }.performKeyInput { pressKey(Key.Escape) }
        val actual = looked.toList() to named.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `why the last answer was refused stays above the step while a hero is made`() = inADesktopWindow {
        // Given
        val refused = "That name can't be used."
        setContent { BookTheme { Play(theNameStep.copy(refusal = refused), WidthClass.Desktop, sentUp(), {}) } }
        waitForIdle()
        val expected = 1

        // When
        val actual = onAllNodesWithText(refused).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private fun sentUp(
        onPick: (Option.Id) -> Unit = {},
        onLook: (Making) -> Unit = {},
        onName: (String, Option.Id?) -> Unit = { _, _ -> },
        onType: (String) -> Unit = {},
        onUndo: () -> Unit = {},
    ) = SentUp(
        onChoose = {}, onEndHere = {}, onPlayAgain = {}, onParty = {}, onClose = {}, onPick = onPick, onLook = onLook, onName = onName, onType = onType,
        onUndo = onUndo,
    )
}
