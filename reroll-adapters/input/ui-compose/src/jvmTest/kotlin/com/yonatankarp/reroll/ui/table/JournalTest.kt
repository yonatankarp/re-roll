package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.LEADS
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.SAVE
import com.yonatankarp.reroll.ui.fixtures.STORY
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_BRAND
import com.yonatankarp.reroll.ui.fixtures.THE_BRAND_FOUND
import com.yonatankarp.reroll.ui.fixtures.THE_FEATHERS_FOUND
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.boundsOf
import com.yonatankarp.reroll.ui.fixtures.focusedLabel
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.pressOnTheBar
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// The journal over the game screen: on the old road the village's brand is found as the run starts, and in the fight
// up the hill path the goblins' feathers.
@OptIn(ExperimentalTestApi::class)
class JournalTest {
    private val fightInTheJournal = theOldRoadOn(Page.of(aWalkIntoTheFight()), open = PlayScreen.Open.Journal)

    @Test
    fun `the journal's button sends up that the journal is to open`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("road"), onJournal = { pressed += JOURNAL }) }
        val expected = listOf(JOURNAL)

        // When
        pressOnTheBar(JOURNAL)
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal's button is offered once the story has ended`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("safe-road")) }
        val expected = 1

        // When
        val actual = onAllNodes(hasContentDescription(JOURNAL) and hasClickAction() and SemanticsMatcher.keyNotDefined(SemanticsProperties.Disabled))
            .fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with j and command with j on the page each send up the journal`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("road"), onJournal = { pressed += JOURNAL }) }
        val expected = listOf(JOURNAL, JOURNAL)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.J) } }
        onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.MetaLeft) { pressKey(Key.J) } }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `j alone sends up nothing`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("road"), onJournal = { pressed += JOURNAL }) }
        val expected = emptyList<String>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.J) }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal takes the keyboard to the tab it shows as it opens`() = inADesktopWindow {
        // Given
        setContent { aPlay(fightInTheJournal) }
        val expected = listOf(STORY)

        // When
        waitForIdle()
        val actual = focusedLabel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with j in the open journal sends up that it is to be put away`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(fightInTheJournal, onJournal = { pressed += JOURNAL }) }
        waitForIdle()
        val expected = listOf(JOURNAL)

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.J) } }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with s in the open journal sends up a save`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(fightInTheJournal, onSave = { pressed += SAVE }) }
        waitForIdle()
        val expected = listOf(SAVE)

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.S) } }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal's story holds every line since the run began`() = inADesktopWindow {
        // Given
        setContent { aPlay(fightInTheJournal) }
        val expected = listOf(1, 2)

        // When
        val actual = listOf(THE_ROAD_READS, THE_AMBUSH_READS).map { onAllNodesWithText(it, substring = true).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal's story opens at its newest line`() = inADesktopWindow {
        // Given
        val past = List(40) { Line(Line.Kind.Scene, "Mile $it of the old road goes by.") }
        val walk = aWalkIntoTheFight().copy(past = past)
        setContent { aPlay(theOldRoadOn(Page.of(walk), open = PlayScreen.Open.Journal)) }
        val expected = listOf(false, true)

        // When
        waitForIdle()
        val actual = listOf("Mile 0 of", "Mile 39 of").map { inView(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tab sends up the tab to show`() = inADesktopWindow {
        // Given
        val shown = mutableListOf<PlayScreen.JournalTab>()
        setContent { aPlay(fightInTheJournal, onTab = { shown += it }) }
        val expected = listOf(PlayScreen.JournalTab.Leads)

        // When
        onNodeWithText(LEADS, substring = true).performClick()
        val actual = shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the tab shown is read out as selected`() = inADesktopWindow {
        // Given
        setContent { aPlay(fightInTheJournal) }
        val expected = listOf(true, false)

        // When
        val actual = listOf(STORY, LEADS).map {
            onNodeWithText(it, substring = true).fetchSemanticsNode().config.getOrElse(SemanticsProperties.Selected) { false }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the leads tab is marked while a clue found since they were seen waits there`() = inADesktopWindow {
        // Given
        setContent { aPlay(fightInTheJournal.copy(leadsSeen = 1)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("$LEADS •").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the leads tab is marked when a secret has a clue found since beside one seen before`() = inADesktopWindow {
        // Given
        val onTheTrail = Page.of(aWalkIntoTheFight()).copy(leads = listOf(Lead(listOf(THE_FEATHERS_FOUND, THE_BRAND_FOUND))))
        setContent { aPlay(theOldRoadOn(onTheTrail, open = PlayScreen.Open.Journal).copy(leadsSeen = 1)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("$LEADS •").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the leads tab is not marked while it is the tab shown`() = inADesktopWindow {
        // Given
        setContent { aPlay(fightInTheJournal.copy(tab = PlayScreen.JournalTab.Leads, leadsSeen = 1)) }
        val expected = 0

        // When
        val actual = onAllNodesWithText("$LEADS •").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the leads tab is not marked once every clue has been seen`() = inADesktopWindow {
        // Given
        setContent { aPlay(fightInTheJournal.copy(leadsSeen = 2)) }
        val expected = 0

        // When
        val actual = onAllNodesWithText("$LEADS •").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the leads mark as new only the clue found since they were last seen`() = inADesktopWindow {
        // Given
        setContent { aPlay(fightInTheJournal.copy(tab = PlayScreen.JournalTab.Leads, leadsSeen = 1)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(NEW).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the leads show each clue found`() = inADesktopWindow {
        // Given
        setContent { aPlay(fightInTheJournal.copy(tab = PlayScreen.JournalTab.Leads)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(THE_BRAND).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no clue found the leads say where the clues will be kept`() = inADesktopWindow {
        // Given
        val page = Page.of(aWalkOnTheOldRoad(at = "home"))
        setContent { aPlay(theOldRoadOn(page, open = PlayScreen.Open.Journal).copy(tab = PlayScreen.JournalTab.Leads)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(NO_LEADS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the journal comes up from below with its story`() = onAPhone {
        // Given
        setContent { aPlay(fightInTheJournal, width = WidthClass.Phone) }
        val expected = 1

        // When
        waitForIdle()
        val actual = onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the platform's back puts the journal away and stays on the game screen`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) } }
        beginTheOldRoad()
        pressOnTheBar(JOURNAL)
        waitForIdle()
        val expected = listOf(0, 1)

        // When
        with(back) { pressBack() }
        val actual = listOf(STORY, HILL_PATH).map { onAllNodesWithText(it, substring = true).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no number key and no press picks a choice behind the journal`() = inADesktopWindow {
        // Given
        val answers = WatchedAnswers()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), answers = answers) }
        beginTheOldRoad()
        pressOnTheBar(JOURNAL)
        waitForIdle()
        val expected = emptyList<Option.Id>()

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.One) }
        onNodeWithText(HILL_PATH, substring = true).performClick()
        waitForIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the number keys pick again once the journal is put away by its keys`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.J) } }
        waitForIdle()
        onAllNodes(isFocused()).onLast().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.J) } }
        waitForIdle()
        val expected = true

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        val actual = onAllNodesWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNodes().isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    /** Whether the text holding [text] is drawn wholly inside a desktop's window, 800 tall. */
    private fun ComposeUiTest.inView(text: String): Boolean = boundsOf(text).let { it.top >= 0.dp && it.bottom <= 800.dp }

    private fun ComposeUiTest.beginTheOldRoad() {
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(titleOf(THE_OLD_ROAD)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
    }

    private companion object {
        const val NEW = "New"
        const val HILL_PATH = "Take the hill path"
    }
}
