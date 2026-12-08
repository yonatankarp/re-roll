package com.yonatankarp.reroll.desktop

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.yonatankarp.reroll.headless.NumberedSeeds
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals

// Each d6 adventure played from the shelf to its end in a desktop window, through the game's real wiring: the d6 packs
// read from their files, each run from a numbered seed, every answer the first choice offered.
@OptIn(ExperimentalTestApi::class)
class PlayedOnTheDesktopTest {
    private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

    // Pictures of the runs are kept only when a folder is given for them, so the owner can see a real run.
    private val shots: Path? = System.getProperty("reroll.shots")?.let(Path::of)

    @Test
    fun `the old road plays from the shelf to its end`() = runDesktopComposeUiTest(WIDTH, HEIGHT) {
        // Given
        setContent { Desktop(repository, NumberedSeeds("desk"), Files.createTempDirectory("saves"), worker = DRAWING, speakers = { null }) }
        val expected = true

        // When
        val actual = playedToTheEnd("Ambush on the Old Road", "old-road")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the house on mere lane plays from the shelf to its end`() = runDesktopComposeUiTest(WIDTH, HEIGHT) {
        // Given
        setContent { Desktop(repository, NumberedSeeds("desk"), Files.createTempDirectory("saves"), worker = DRAWING, speakers = { null }) }
        val expected = true

        // When
        val actual = playedToTheEnd("The House on Mere Lane", "mere-lane")

        // Then
        assertEquals(expected, actual)
    }

    /**
     * Opens [adventure] from the shelf, begins it, and answers the first choice offered until the story ends, ending
     * the adventure early when asked; whether it came to its end within a long run's answers. Pictures are kept as
     * [name] at the start, at the next page with choices, and at the end.
     */
    private fun DesktopComposeUiTest.playedToTheEnd(adventure: String, name: String): Boolean {
        waitUntil { shows(adventure) }
        onNodeWithText(adventure).performClick()
        waitUntil { shows(BEGIN) }
        onNodeWithText(BEGIN).performClick()
        waitUntil { shows("1") }
        keep("$name-start")
        var middleKept = false
        repeat(LONGEST_RUN) {
            if (shows(PLAY_AGAIN)) {
                keep("$name-end")
                return true
            }
            if (!middleKept && it > 0 && shows("1")) {
                keep("$name-middle")
                middleKept = true
            }
            if (shows(END_HERE)) onNodeWithText(END_HERE).performClick() else firstChoice().performClick()
            waitForIdle()
            waitUntil { shows("1") || shows(PLAY_AGAIN) || shows(END_HERE) }
        }
        return false
    }

    private fun ComposeUiTest.firstChoice() = onAllNodesWithText("1", useUnmergedTree = true)[0]

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = text.length > 1, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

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

        /** More answers than any d6 adventure asks for, so a run that never ends fails rather than hangs. */
        const val LONGEST_RUN = 200

        const val BEGIN = "Begin the adventure"
        const val PLAY_AGAIN = "Play again"
        const val END_HERE = "End the adventure here"
    }
}
