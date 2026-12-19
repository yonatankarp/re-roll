package com.yonatankarp.reroll.desktop

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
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

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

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

        /** The haunted house's ending, as its last line tells it. */
        const val ENDING = "Cold air and starlight hit you"
    }
}
