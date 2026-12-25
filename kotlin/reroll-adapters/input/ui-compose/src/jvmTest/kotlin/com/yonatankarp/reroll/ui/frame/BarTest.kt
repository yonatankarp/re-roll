package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.fixtures.ASH
import com.yonatankarp.reroll.ui.fixtures.BACK
import com.yonatankarp.reroll.ui.fixtures.HeroInTheMaking
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.REST
import com.yonatankarp.reroll.ui.fixtures.SAVE_THE_GAME
import com.yonatankarp.reroll.ui.fixtures.UNDO
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import com.yonatankarp.reroll.ui.table.bar
import kotlin.test.Test
import kotlin.test.assertEquals

// The bar's three states, each item in its place: off a run, while a hero is made, and through the rest of a run.
@OptIn(ExperimentalTestApi::class)
class BarTest {
    private val intents = PressedOnTheBar()
    private val leaving = mutableListOf<String>()

    private fun ComposeUiTest.theBarOver(screen: PlayScreen?, width: WidthClass = WidthClass.Desktop) = setContent {
        BookTheme { TopBar(width, screen?.bar(intents) { leaving += MENU }, menuOpen = false, onMenu = { intents.toggleMenu() }) }
    }

    /** What each control of the bar is read out as, in the order the keyboard reaches them. */
    private fun ComposeUiTest.controls(): List<String> =
        onAllNodes(hasClickAction()).fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription].joinToString() }

    @Test
    fun `off a run the bar holds the menu alone`() = inADesktopWindow {
        // Given
        theBarOver(null)
        val expected = listOf(MENU)

        // When
        val actual = controls()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while a hero is made the bar holds back, the steps done and the menu`() = inADesktopWindow {
        // Given
        theBarOver(theOldRoadOn(Page.of(HeroInTheMaking("creation-abilities"))))
        val expected = listOf(BACK, "Species", "Class", "Background", MENU)

        // When
        val actual = controls()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `during a run a desktop's bar holds the vitals, rest, party, journal, save and the menu`() = inADesktopWindow {
        // Given
        theBarOver(theOldRoadAt("road"))
        val expected = listOf(ASHS_VITALS, REST, PARTY, JOURNAL, SAVE_THE_GAME, MENU)

        // When
        val actual = controls()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `during a run a phone's bar holds the vitals and the menu`() = onAPhone {
        // Given
        theBarOver(theOldRoadAt("road"), WidthClass.Phone)
        val expected = listOf(ASHS_VITALS, MENU)

        // When
        val actual = controls()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight rest keeps its place, read out as having none now, and is still pressed to say why`() = inADesktopWindow {
        // Given
        theBarOver(theOldRoadAt("fight"))
        val expected: Pair<String?, List<String>> = NONE_NOW to listOf(REST)

        // When
        val said = onNodeWithContentDescription(REST).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        onNodeWithContentDescription(REST).performClick()
        val actual = said to intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the scene offers rests rest says nothing more of itself`() = inADesktopWindow {
        // Given
        theBarOver(theOldRoadAt("road"))
        val expected = null

        // When
        val actual = onNodeWithContentDescription(REST).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drawer open over the page is read as open on its button`() = inADesktopWindow {
        // Given
        theBarOver(theOldRoadAt("road", open = PlayScreen.Open.Journal))
        val expected = OPEN

        // When
        val actual = onNodeWithContentDescription(JOURNAL).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the story has ended save is said to be unavailable and does nothing`() = inADesktopWindow {
        // Given
        theBarOver(theOldRoadAt("safe-road"))
        val expected = true to emptyList<String>()

        // When
        val unavailable = SemanticsProperties.Disabled in onNodeWithContentDescription(SAVE_THE_GAME).fetchSemanticsNode().config
        onNodeWithContentDescription(SAVE_THE_GAME).performClick()
        val actual = unavailable to intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the vitals pressed open the party's sheets`() = inADesktopWindow {
        // Given
        theBarOver(theOldRoadAt("road"))
        val expected = listOf(PARTY)

        // When
        onNodeWithContentDescription(ASHS_VITALS).performClick()
        val actual = intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back while a hero is made and the last step cannot be taken back leaves`() = inADesktopWindow {
        // Given
        theBarOver(theOldRoadOn(Page.of(HeroInTheMaking("creation-species"))))
        val expected = listOf(MENU) to emptyList<String>()

        // When
        onNodeWithContentDescription(BACK).performClick()
        val actual = leaving to intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back at the ways in, with nothing to take back, leaves rather than looking at them again`() = inADesktopWindow {
        // Given
        val looked = mutableListOf<String>()
        val atTheWaysIn = theOldRoadOn(Page.of(HeroInTheMaking("creation-ways-in")))
        val bar = atTheWaysIn.bar(intents, toTheWaysIn = { looked += WAYS_IN }) { leaving += MENU }
        setContent { BookTheme { TopBar(WidthClass.Desktop, bar, menuOpen = false, onMenu = {}) } }
        val expected = emptyList<String>() to listOf(MENU)

        // When
        onNodeWithContentDescription(BACK).performClick()
        val actual = looked.toList() to leaving.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back from past the ways in looks at them all again, taking nothing back`() = inADesktopWindow {
        // Given
        val looked = mutableListOf<String>()
        val readyHeroes = RecordedView.of("creation-ways-in").creation.doors.first()
        val past = theOldRoadOn(Page.of(HeroInTheMaking("creation-ways-in"))).copy(making = Making.Through(readyHeroes))
        val bar = past.bar(intents, toTheWaysIn = { looked += WAYS_IN }) { leaving += MENU }.copy(undoable = true)
        setContent { BookTheme { TopBar(WidthClass.Desktop, bar, menuOpen = false, onMenu = {}) } }
        val expected = listOf(WAYS_IN) to (emptyList<String>() to emptyList<String>())

        // When
        onNodeWithContentDescription(BACK).performClick()
        val actual = looked.toList() to (leaving.toList() to intents.pressed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back while a hero is made takes back the last step where it can`() = inADesktopWindow {
        // Given
        val making = theOldRoadOn(Page.of(HeroInTheMaking("creation-species"))).bar(intents) { leaving += MENU }
        setContent { BookTheme { TopBar(WidthClass.Desktop, making.copy(undoable = true), menuOpen = false, onMenu = {}) } }
        val expected = emptyList<String>() to listOf(UNDO)

        // When
        onNodeWithContentDescription(BACK).performClick()
        val actual = leaving to intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the labels do not fit beside the name the figures show their values alone`() = onAPhone {
        // Given
        val longLabels = Sheet(ASH.actor, ASH.title, ASH.subtitle, listOf(Sheet.Row("Hit points of the hero just now", "9/12"), Sheet.Row("Armour class when struck", "16")), ASH.tags)
        setContent { BookTheme { TopBar(WidthClass.Phone, theOldRoadAt("road").bar(intents) {}.copy(player = longLabels), false, {}) } }
        val expected = 1

        // When
        val actual = onAllNodesWithText(ASHS_VALUES, useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a bar too narrow for them the figures are left out whole rather than cut short`() = onAPhone {
        // Given
        setContent { BookTheme { Box(Modifier.width(NARROW_BAR)) { TopBar(WidthClass.Phone, theOldRoadAt("road").bar(intents) {}, false, {}) } } }
        val expected = 0

        // When
        val actual = onAllNodesWithText(ASHS_VALUES, useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The values of Ash's figures as the bar shows them where only they fit. */
        const val ASHS_VALUES = "9/12 · 16"

        /** A bar narrower than the smallest phone, too narrow for the hero's name and figures together. */
        val NARROW_BAR = 200.dp

        /** Ash's vitals as read out: her name, then each figure her sheet keeps in view by its label. */
        const val ASHS_VITALS = "Ash, HP 9/12, AC 16"

        /** What the bar's Back is seen to do where it looks at every way in again. */
        const val WAYS_IN = "every way in"
    }

    @Test
    fun `in a fight the phone's more keeps rest, read out as having none now, and still pressed to say why`() = onAPhone {
        // Given
        setContent { BookTheme { MoreItems(checkNotNull(theOldRoadAt("fight").bar(intents) { leaving += MENU })) } }
        val expected: Pair<String?, List<String>> = NONE_NOW to listOf(REST)

        // When
        val said = onNodeWithContentDescription(REST).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        onNodeWithContentDescription(REST).performClick()
        val actual = said to intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the scene offers rests the phone's more says nothing more of rest`() = onAPhone {
        // Given
        setContent { BookTheme { MoreItems(checkNotNull(theOldRoadAt("road").bar(intents) { leaving += MENU })) } }
        val expected: String? = null

        // When
        val actual = onNodeWithContentDescription(REST).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

        // Then
        assertEquals(expected, actual)
    }

}
