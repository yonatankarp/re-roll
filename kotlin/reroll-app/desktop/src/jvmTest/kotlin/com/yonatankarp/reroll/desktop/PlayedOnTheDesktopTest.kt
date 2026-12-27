package com.yonatankarp.reroll.desktop

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.yonatankarp.reroll.ui.board.BOARD
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

// Each shipped adventure opened from the shelf in a desktop window, through the game's real wiring over what the
// installers carry: the D&D adventures read from the bundle, a run begun from a seed of its own, which opens on the
// choice of a hero, with a ready hero of every class among the ways in, and the haunted house played to its ending.
@OptIn(ExperimentalTestApi::class)
class PlayedOnTheDesktopTest {
    // Pictures of the runs are kept only when a folder is given for them, so the owner can see a real run.
    private val shots: Path? = System.getProperty("reroll.shots")?.let(Path::of)

    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    @Test
    fun `the old road opens from the shelf on the choice of a hero`() = runDesktopComposeUiTest(WIDTH, HEIGHT) {
        // Given
        setContent { Desktop(bundled, OneSeed("desk-0"), Files.createTempDirectory("saves"), worker = DRAWING, speakers = { null }) }
        val expected = true

        // When
        val actual = begun("Ambush on the Old Road", "old-road")

        // Then
        assertEquals(expected, actual)
    }

    // From bot-0 the wizard tries the cellar door, keeps moving past the footsteps above and forces the lock, and
    // gets out onto the lane.
    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    @Test
    fun `the house on mere lane is played from the shelf to its ending`() = runDesktopComposeUiTest(WIDTH, HEIGHT, testTimeout = PLAYED) {
        // Given
        setContent { Desktop(bundled, OneSeed("bot-0"), Files.createTempDirectory("saves"), worker = DRAWING, speakers = { null }) }
        begun("The House on Mere Lane", "mere-lane")
        val expected = true

        // When
        listOf("Human Wizard", "Try the cellar door", "Keep moving", "Force the lock").forEach { choice ->
            waitUntil(timeoutMillis = OPENING) { shows(choice) }
            onAllNodesWithText(choice, substring = true, useUnmergedTree = true).onFirst().performClick()
        }
        waitUntil(timeoutMillis = OPENING) { shows(ENDING) }
        keep("mere-lane-ending")
        val actual = shows(ENDING)

        // Then
        assertEquals(expected, actual)
    }

    // From u8a the wizard checks the treeline, carries on and drives the goblins off; in the fight, keeping its place,
    // a click on the goblin chief's token on the board narrows the turn to what is aimed at him, and the dagger thrown
    // from there, with Disadvantage, misses on the 8 kept, the 14 set aside; the miss is kept, not rerolled, and the
    // turn's action is spent. The turn is then ended, so the others' turns play on the board. It is played with less
    // motion, as the system may ask for: each cue of the fight snaps and shows for less time instead of moving frame by
    // frame, which is where nearly all of the test's time went, and the rolls and the turn are the same.
    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    @Test
    fun `a dagger is thrown in the old road's fight from a click on the goblin chief on the board`() = runDesktopComposeUiTest(WIDTH, HEIGHT, testTimeout = PLAYED) {
        // Given
        setContent { Desktop(bundled, OneSeed("u8a"), Files.createTempDirectory("saves"), worker = DRAWING, speakers = { null }, still = true) }
        begun("Ambush on the Old Road", "old-road")
        listOf(READY_WIZARD, CHECK_THE_TREELINE, CARRY_ON, DRIVE_THEM_OFF, KEEP_YOUR_PLACE).forEach { choice ->
            waitUntil(timeoutMillis = OPENING) { shows(choice) || shows(OLD_ROAD_PLATE, description = true) }
            if (shows(OLD_ROAD_PLATE, description = true)) onAllNodesWithContentDescription(OLD_ROAD_PLATE, substring = true).onFirst().performClick()
            waitUntil(timeoutMillis = OPENING) { shows(choice) }
            onAllNodesWithText(choice, substring = true, useUnmergedTree = true).onFirst().performClick()
        }
        waitUntil(timeoutMillis = OPENING) { shows(THROW_THE_DAGGER) }
        keep("old-road-board")
        val expected = true to false

        // When
        val board = onNodeWithTag(BOARD).fetchSemanticsNode().boundsInRoot
        val chief = onAllNodes(hasContentDescription(GOBLIN_CHIEF, substring = true) and hasClickAction())
        chief[chief.fetchSemanticsNodes().indexOfFirst { board.contains(it.boundsInRoot.center) }].performMouseInput { click() }
        waitUntil(timeoutMillis = OPENING) { shows(AIMED_AT_THE_CHIEF) }
        onAllNodesWithText(THROW_THE_DAGGER, substring = true, useUnmergedTree = true).onFirst().performClick()
        keep("old-road-dice")
        waitUntil(timeoutMillis = OPENING) { shows(KEEP_THE_MISS) }
        val told = shows(MISSED)
        onNodeWithText(KEEP_THE_MISS).performClick()
        waitUntil(timeoutMillis = OPENING) { shows(END_YOUR_TURN) }
        val actual = told to shows(THROW_THE_DAGGER)
        // The clock held, so the picture catches the others' turns playing out on the board, not their end.
        mainClock.autoAdvance = false
        onNodeWithText(END_YOUR_TURN).performClick()
        mainClock.advanceTimeBy(CUE_PLAYING)
        keep("old-road-cue")
        mainClock.autoAdvance = true

        // Then
        assertEquals(expected, actual)
    }

    // A run begun is not kept until it is answered; the answer use case the desktop wires keeps it under its autosave.
    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    @Test
    fun `a run begun on the desktop is kept under its autosave only once it is answered`() = runDesktopComposeUiTest(WIDTH, HEIGHT, testTimeout = PLAYED) {
        // Given
        val saves = Files.createTempDirectory("saves")
        setContent { Desktop(bundled, OneSeed("bot-0"), saves, worker = DRAWING, speakers = { null }) }
        val expected = emptyList<String>() to listOf("bot-0-autosave.json")

        // When
        begun("The House on Mere Lane", "mere-lane")
        val begun = autosaves(saves)
        onAllNodesWithText("Human Wizard", substring = true, useUnmergedTree = true).onFirst().performClick()
        waitUntil(timeoutMillis = OPENING) { shows("Try the cellar door") }
        val actual = begun to autosaves(saves)

        // Then
        assertEquals(expected, actual)
    }

    // On Story, which forgives taking a choice back, the undo use case the desktop wires keeps the run taken back under
    // its autosave, as it was before the answer.
    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    @Test
    fun `an answer taken back on the desktop is kept under its autosave`() = runDesktopComposeUiTest(WIDTH, HEIGHT, testTimeout = PLAYED) {
        // Given
        val saves = Files.createTempDirectory("saves")
        setContent { Desktop(bundled, OneSeed("bot-0"), saves, worker = DRAWING, speakers = { null }) }
        begun("The House on Mere Lane", "mere-lane", difficulty = STORY)
        onAllNodesWithText("Human Wizard", substring = true, useUnmergedTree = true).onFirst().performClick()
        waitUntil(timeoutMillis = OPENING) { shows("Try the cellar door") }
        val expected = autosaved(saves)
        onAllNodesWithText("Try the cellar door", substring = true, useUnmergedTree = true).onFirst().performClick()
        waitUntil(timeoutMillis = OPENING) { autosaved(saves) != expected }

        // When
        onNodeWithContentDescription(MENU).performClick()
        waitUntil { shows(UNDO) }
        onNodeWithText(UNDO).performClick()
        waitUntil(timeoutMillis = OPENING) { shows(UNDONE) }
        val actual = autosaved(saves)

        // Then
        assertEquals(expected, actual)
    }

    /** The names of the autosaves among [saves]. */
    private fun autosaves(saves: Path): List<String> = Files.walk(saves).use { files ->
        files.map { it.fileName.toString() }.filter { it.endsWith("-autosave.json") }.toList()
    }

    /** The text of the one autosave among [saves]. */
    private fun autosaved(saves: Path): String = Files.walk(saves).use { files ->
        files.filter { it.fileName.toString().endsWith("-autosave.json") }.toList().single().toFile().readText()
    }

    /**
     * Opens [adventure] from the shelf, begins it, on [difficulty] where one is given, and goes in by the ready heroes;
     * whether a ready barbarian is then among them. A picture is kept as [name] once it is.
     */
    private fun DesktopComposeUiTest.begun(adventure: String, name: String, difficulty: String? = null): Boolean {
        waitUntil { shows(adventure) }
        onNodeWithText(adventure).performClick()
        waitUntil { shows(BEGIN) }
        difficulty?.let { onAllNodesWithText(it, useUnmergedTree = true).onFirst().performClick() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = OPENING) { shows(READY_HEROES) }
        onNodeWithText(READY_HEROES).performClick()
        waitUntil { shows(READY_BARBARIAN) }
        keep("$name-hero")
        return shows(READY_BARBARIAN)
    }

    /** Whether the page shows [text], or, with [description], reads it out. */
    private fun ComposeUiTest.shows(text: String, description: Boolean = false): Boolean =
        (if (description) onAllNodesWithContentDescription(text, substring = true, useUnmergedTree = true) else onAllNodesWithText(text, substring = true, useUnmergedTree = true))
            .fetchSemanticsNodes().isNotEmpty()

    private fun DesktopComposeUiTest.keep(name: String) {
        val folder = shots ?: return
        waitForIdle()
        folder.toFile().mkdirs()
        ImageIO.write(captureToImage().toAwtImage(), "png", folder.resolve("$name.png").toFile())
    }

    private companion object {
        const val WIDTH = 1280
        const val HEIGHT = 800

        /**
         * The screens work on the thread that draws, which the test waits for, so a page read after a press is never
         * the one the press is about to replace.
         */
        val DRAWING = EmptyCoroutineContext

        /** How long a run may take to open: D&D's rules are put together from the content it reads first. */
        const val OPENING = 30_000L

        /** How long a whole run may take, on the slowest machine an installer is built on, past the default minute. */
        val PLAYED = 5.minutes

        const val BEGIN = "Begin the adventure"
        const val READY_HEROES = "Pick a ready hero"
        const val READY_BARBARIAN = "Grenna Stormhide"
        const val MENU = "Menu"
        const val UNDO = "Undo last choice"
        const val UNDONE = "Your last choice is undone."
        const val STORY = "Story"

        /** The old road's choices on the way to its fight, as u8a's run answers them. */
        const val READY_WIZARD = "Corin Vale"
        const val CHECK_THE_TREELINE = "Check the treeline"
        const val CARRY_ON = "Carry on"
        const val DRIVE_THEM_OFF = "Drive them off"
        const val KEEP_YOUR_PLACE = "Keep your place"

        /** The old road's title page, as it reads out. */
        const val OLD_ROAD_PLATE = "Ambush on the Old Road:"

        /** The fight's foe the hero aims at, its token on the board as read out, the turn narrowed to it, and the dagger thrown at it, by the name its row is drawn with. */
        const val GOBLIN_CHIEF = "Goblin Chief"
        const val AIMED_AT_THE_CHIEF = "Aimed at Goblin Chief"
        const val THROW_THE_DAGGER = "Throw Dagger"

        /** The dagger's miss kept, and as the page tells it. */
        const val KEEP_THE_MISS = "Keep the miss"
        const val MISSED = "rolled 8, total 16 against AC 17, miss."
        const val END_YOUR_TURN = "End your turn"

        /** How far into the others' turns the picture of a cue is taken, in milliseconds. */
        const val CUE_PLAYING = 1_200L

        /** The haunted house's ending, as its last line tells it. */
        const val ENDING = "Cold air and starlight hit you"
    }
}
