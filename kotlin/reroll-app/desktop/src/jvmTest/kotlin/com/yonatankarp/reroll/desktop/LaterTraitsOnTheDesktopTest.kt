package com.yonatankarp.reroll.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.AutosaveService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

// A species' trait that starts at character level 5 on a level 1 hero's sheet, through the game's real wiring over what
// the installers carry: the goblin ambush begun with its ready barbarian, a goliath, or its ready monk, a dragonborn,
// through the use cases the window calls, then taken up by Continue from its autosave, and the party's drawer opened on
// the trait. Its name is followed by "(from level 5)" (owner, #287). Pictures are kept only when a folder is given for
// them, so the owner can see the real sheet, at a desktop's 1280 by 800 and at a phone's 400 by 860.
@OptIn(ExperimentalTestApi::class)
class LaterTraitsOnTheDesktopTest {
    private val shots: Path? = System.getProperty("reroll.shots")?.let(Path::of)

    @Test
    fun `the ready goliath barbarian's sheet lists large form from level 5`() =
        onTheSheet("barbarian", "Large Form", WIDTH, HEIGHT, "barbarian-desktop")

    @Test
    fun `the ready goliath barbarian's sheet lists large form from level 5 in a window as narrow as a phone`() =
        onTheSheet("barbarian", "Large Form", PHONE_WIDTH, PHONE_HEIGHT, "barbarian-phone")

    @Test
    fun `the ready dragonborn monk's sheet lists draconic flight from level 5`() =
        onTheSheet("monk", "Draconic Flight", WIDTH, HEIGHT, "monk-desktop")

    @Test
    fun `the ready dragonborn monk's sheet lists draconic flight from level 5 in a window as narrow as a phone`() =
        onTheSheet("monk", "Draconic Flight", PHONE_WIDTH, PHONE_HEIGHT, "monk-phone")

    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    private fun onTheSheet(characterClass: String, trait: String, width: Int, height: Int, shot: String) =
        runDesktopComposeUiTest(width, height, testTimeout = PLAYED) {
            // Given
            val saves = Files.createTempDirectory("saves")
            begunAs(characterClass, saves)
            setContent { Desktop(bundled, OneSeed(SEED), saves, worker = DRAWING, speakers = { null }) }
            waitUntil(timeoutMillis = OPENING) { shows(CONTINUE) }
            onAllNodes(hasText(CONTINUE) and hasClickAction()).onFirst().performClick()
            val party = hasContentDescription(PARTY, substring = true) and hasClickAction()
            waitUntil(timeoutMillis = OPENING) { onAllNodes(party).fetchSemanticsNodes().isNotEmpty() }
            onAllNodes(party).onFirst().performClick()
            waitUntil(timeoutMillis = OPENING) { shows(trait) }
            val expected = true

            // When
            onAllNodesWithText(trait, substring = true, useUnmergedTree = true).onFirst().performScrollTo()
            // The pointer taken off what it last pressed, so no tooltip stands in the picture.
            onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
            keep(shot)
            val actual = shows("$trait (from level 5)")

            // Then
            assertEquals(expected, actual)
        }

    /** The goblin ambush begun from seed [SEED] with its ready hero of [characterClass], kept under its autosave in [saves]. */
    private fun begunAs(characterClass: String, saves: Path) {
        val answer = AnswerDecisionService(AutosaveService(FileSaveStore(saves)))
        var session = when (val started = StartRunService(shippedAdventures(bundled), OneSeed(SEED), autosave = null)(GOBLIN_AMBUSH, emptyMap())) {
            is Started.Playing -> started.session
            is Started.Refused -> error("The adventure is refused: ${started.issues}")
        }
        listOf("ready:srd52:class/$characterClass", "accept").forEach { option ->
            session = when (val answered = answer(session, Option.Id(option))) {
                is Answered.Next -> answered.session
                is Answered.Refused -> error("$option refused at ${session.pending?.id}: ${answered.reason.said}")
            }
        }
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
        const val PHONE_WIDTH = 400
        const val PHONE_HEIGHT = 860

        val DRAWING = EmptyCoroutineContext
        const val OPENING = 30_000L
        val PLAYED = 5.minutes

        const val SEED = "u8a"
        val GOBLIN_AMBUSH = PluginId.of("goblin-ambush")

        const val CONTINUE = "Continue"
        const val PARTY = "Party"
    }
}
