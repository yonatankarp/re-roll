package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.END_HERE
import com.yonatankarp.reroll.ui.fixtures.KEEP_PLAYING
import com.yonatankarp.reroll.ui.fixtures.LEAVE
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PLAY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_TITLE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.THE_SAFE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.WatchedRestarts
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.leaveByTheMenu
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// From the setup's Begin into a run on the old road, through it, and back to the shelf, through the game's own routes.
@OptIn(ExperimentalTestApi::class)
class PlayRouteTest {
    private fun ComposeUiTest.beginTheOldRoad() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
    }

    private fun ComposeUiTest.take(choice: String, next: String) {
        onNodeWithText(choice, substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(next) }
    }

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `beginning the adventure starts its run with the settings chosen`() = inADesktopWindow {
        // Given
        val starts = WatchedStarts()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE), starts = starts) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Swift").performClick()
        val expected = listOf(PluginId.of(THE_OLD_ROAD) to mapOf(PACE.id to Option.Id("swift")))

        // When
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
        val actual = starts.asked.map { (adventure, settings, _) -> adventure to settings }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice taken carries the run on to its next page`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        val expected = listOf(true, false)

        // When
        take(HILL_PATH, THE_AMBUSH_READS)
        val actual = listOf(shows(THE_AMBUSH_READS), shows(THE_ROAD_READS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back while the story goes on asks before leaving`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) } }
        beginTheOldRoad()
        val expected = listOf(true, true, false)

        // When
        with(back) { pressBack() }
        val actual = listOf(shows("Leave this adventure?"), shows(THE_ROAD_READS), shows(CHOOSE_AN_ADVENTURE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back where the last choice could be taken back still asks before leaving, taking nothing back`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        val intoTheFight = StartsAt(aWalkOnTheOldRoad(forgiving = true).walkedTo("fight"))
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), starts = intoTheFight) } }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_AMBUSH_READS) }
        val expected = listOf(true, true, false)

        // When
        with(back) { pressBack() }
        val actual = listOf(shows("Leave this adventure?"), shows(THE_AMBUSH_READS), shows(THE_ROAD_READS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping on playing after back stays in the run`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) } }
        beginTheOldRoad()
        with(back) { pressBack() }
        val expected = listOf(false, true)

        // When
        onNodeWithText(KEEP_PLAYING).performClick()
        waitForIdle()
        val actual = listOf(shows("Leave this adventure?"), shows(THE_ROAD_READS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leaving the adventure after back returns to the shelf`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) } }
        beginTheOldRoad()
        with(back) { pressBack() }
        val expected = listOf(true, false)

        // When
        onNodeWithText(LEAVE).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val actual = listOf(shows(CHOOSE_AN_ADVENTURE), shows(THE_ROAD_READS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back once the story has ended returns to the shelf without asking`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) } }
        beginTheOldRoad()
        take(HILL_PATH, THE_AMBUSH_READS)
        take("Shortbow", THE_SAFE_ROAD_READS)
        val expected = listOf(true, false)

        // When
        with(back) { pressBack() }
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val actual = listOf(shows(CHOOSE_AN_ADVENTURE), shows("Leave this adventure?"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu's back to the menu while the story goes on asks before leaving`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        val expected = listOf(true, true, false)

        // When
        leaveByTheMenu()
        waitForIdle()
        val actual = listOf(shows(LEAVE_THIS_ADVENTURE), shows(THE_ROAD_READS), shows(CHOOSE_AN_ADVENTURE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping on playing after the menu's back to the menu stays in the run`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        leaveByTheMenu()
        waitForIdle()
        val expected = listOf(false, true)

        // When
        onNodeWithText(KEEP_PLAYING).performClick()
        waitForIdle()
        val actual = listOf(shows(LEAVE_THIS_ADVENTURE), shows(THE_ROAD_READS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leaving the adventure after the menu's back to the menu returns to the shelf`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        leaveByTheMenu()
        waitForIdle()
        val expected = listOf(true, false)

        // When
        onNodeWithText(LEAVE).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val actual = listOf(shows(CHOOSE_AN_ADVENTURE), shows(THE_ROAD_READS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu's back to the menu once an answer is kept returns to the shelf without asking`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        take(HILL_PATH, THE_AMBUSH_READS)
        val expected = listOf(true, false)

        // When
        leaveByTheMenu()
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val actual = listOf(shows(CHOOSE_AN_ADVENTURE), shows(LEAVE_THIS_ADVENTURE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu's back to the menu once the story has ended returns to the shelf without asking`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        take(HILL_PATH, THE_AMBUSH_READS)
        take("Shortbow", THE_SAFE_ROAD_READS)
        val expected = listOf(true, false)

        // When
        leaveByTheMenu()
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val actual = listOf(shows(CHOOSE_AN_ADVENTURE), shows(LEAVE_THIS_ADVENTURE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the menu's back to the menu while the story goes on asks before leaving`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        val expected = listOf(true, true)

        // When
        leaveByTheMenu()
        waitForIdle()
        val actual = listOf(shows(LEAVE_THIS_ADVENTURE), shows(THE_ROAD_READS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the way back to the menu from an ending returns to the shelf`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        take(HILL_PATH, THE_AMBUSH_READS)
        take("Shortbow", THE_SAFE_ROAD_READS)
        val expected = listOf(true, false)

        // When
        onNodeWithText(BACK_TO_THE_MENU).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val actual = listOf(shows(CHOOSE_AN_ADVENTURE), shows(THE_SAFE_ROAD_READS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `playing again from an ending starts the road over`() = inADesktopWindow {
        // Given
        val restarts = WatchedRestarts()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), restarts = restarts) }
        beginTheOldRoad()
        take(HILL_PATH, THE_AMBUSH_READS)
        take("Shortbow", THE_SAFE_ROAD_READS)
        val expected = 1 to true

        // When
        take(PLAY_AGAIN, THE_ROAD_READS)
        val actual = restarts.asked.size to shows(THE_ROAD_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text the first choice stays in view below a long scene`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        largerBy(LARGEST_STEP)
        waitForIdle()
        val expected = true

        // When
        val window = onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val actual = onNodeWithText(HILL_PATH, substring = true).getUnclippedBoundsInRoot().bottom <= window.bottom

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run titles the window by its adventure and the scene it stands in`() = inADesktopWindow {
        // Given
        val titles = mutableListOf<String?>()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), onTitle = { titles += it }) }
        beginTheOldRoad()
        val expected = "${titleOf(THE_OLD_ROAD)} — $THE_AMBUSH_TITLE"

        // When
        take(HILL_PATH, THE_AMBUSH_READS)
        val actual = titles.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leaving a run names no adventure in the window's title`() = inADesktopWindow {
        // Given
        val titles = mutableListOf<String?>()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), onTitle = { titles += it }) }
        beginTheOldRoad()
        take("Turn back home", END_HERE)
        onNodeWithText(END_HERE).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BACK_TO_THE_MENU) }
        val expected: String? = null

        // When
        onNodeWithText(BACK_TO_THE_MENU).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val actual = titles.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new page comes in over a quarter of a second and then holds still`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        waitForIdle()
        mainClock.autoAdvance = false
        val expected = listOf(false, true)

        // When
        onNodeWithText(HILL_PATH, substring = true).performClick()
        mainClock.advanceTimeUntil { shows(THE_AMBUSH_READS) }
        mainClock.advanceTimeBy(QUARTER_SECOND - A_FEW_FRAMES)
        val nearlyIn = pageNow()
        mainClock.advanceTimeBy(A_FEW_FRAMES + A_FEW_FRAMES)
        val settled = pageNow()
        mainClock.advanceTimeBy(QUARTER_SECOND)
        val actual = listOf(nearlyIn.contentEquals(settled), settled.contentEquals(pageNow()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no number key picks a choice behind the menu`() = inADesktopWindow {
        // Given
        val answers = WatchedAnswers()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), answers = answers) }
        beginTheOldRoad()
        openTheMenu()
        waitForIdle()
        val expected = emptyList<Option.Id>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    /** The pixels of the scene's lines as drawn this moment. */
    private fun ComposeUiTest.pageNow(): IntArray {
        val drawn = onNodeWithText(THE_AMBUSH_READS, substring = true).captureToImage()
        return IntArray(drawn.width * drawn.height).also { drawn.readPixels(it) }
    }

    private companion object {
        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4

        const val HILL_PATH = "Take the hill path"

        /** The start of the question whether to leave the adventure. */
        const val LEAVE_THIS_ADVENTURE = "Leave this adventure?"

        /** How long a page takes to come in, as the book's quiet turn sets it. */
        const val QUARTER_SECOND = 250L

        /** Long enough for a fade begun a frame or two late to finish, and far short of the fade itself. */
        const val A_FEW_FRAMES = 50L
    }
}
