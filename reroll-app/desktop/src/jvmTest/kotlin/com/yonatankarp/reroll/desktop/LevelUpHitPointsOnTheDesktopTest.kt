package com.yonatankarp.reroll.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.AutosaveService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

// "Hit Points at level up" through the game's real wiring over what the installers carry: chosen as Ask each time on
// the old road's setup, and the level's Hit Points asked in the desktop window once a run of the goblin ambush asked
// each time, played from seed u8a through the use cases the window calls to the party's level, is taken up again by
// Continue from its autosave. Pictures are kept only when a folder is given for them, so the owner can see the real
// game at those moments, at a desktop's 1280 by 800 and at a phone's 400 by 860. The Hit Die rolled for the level, and
// the one the hurt wizard of seed s10f spends in the camp's short rest, are thrown on the table as the hero's own d6.
@OptIn(ExperimentalTestApi::class)
class LevelUpHitPointsOnTheDesktopTest {
    private val shots: Path? = System.getProperty("reroll.shots")?.let(Path::of)

    @Test
    fun `asking each time is chosen on the setup beside the difficulty`() = onTheSetup(WIDTH, HEIGHT, "01-setup-desktop")

    @Test
    fun `asking each time is chosen on the setup in a window as narrow as a phone`() = onTheSetup(PHONE_WIDTH, PHONE_HEIGHT, "01-setup-phone")

    @Test
    fun `the level's hit points are asked as tiles in the window, and rolling throws its hit die and takes the level`() =
        atTheLevel(WIDTH, HEIGHT, "02-ask-desktop", "04-rolled-desktop")

    @Test
    fun `the level's hit points are asked as tiles in a window as narrow as a phone, and rolling throws its hit die and takes the level`() =
        atTheLevel(PHONE_WIDTH, PHONE_HEIGHT, "02-ask-phone", "04-rolled-phone")

    @Test
    fun `a hit die spent in a short rest is thrown on the table`() = inTheRest(WIDTH, HEIGHT, "05-short-rest-desktop")

    @Test
    fun `a hit die spent in a short rest is thrown on the table in a window as narrow as a phone`() =
        inTheRest(PHONE_WIDTH, PHONE_HEIGHT, "05-short-rest-phone")

    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    private fun onTheSetup(width: Int, height: Int, shot: String) = runDesktopComposeUiTest(width, height) {
        // Given
        setContent { Desktop(bundled, OneSeed("u8a"), Files.createTempDirectory("saves"), worker = DRAWING, speakers = { null }) }
        waitUntil { shows(OLD_ROAD) }
        onNodeWithText(OLD_ROAD).performClick()
        waitUntil(timeoutMillis = OPENING) { shows(ASK_EACH_TIME) }
        val expected = listOf(true, false)

        // When
        onNodeWithText(ASK_EACH_TIME).performScrollTo().performClick()
        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
        waitForIdle()
        keep(shot)
        val actual = listOf(ASK_EACH_TIME, AVERAGE).map { selected(it) }

        // Then
        assertEquals(expected, actual)
    }

    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    private fun atTheLevel(width: Int, height: Int, shot: String, thrownShot: String) = runDesktopComposeUiTest(width, height, testTimeout = PLAYED) {
        // Given
        val saves = Files.createTempDirectory("saves")
        playedToTheHitPoints(saves)
        setContent { Desktop(bundled, OneSeed("u8a"), saves, worker = DRAWING, speakers = { null }) }
        waitUntil(timeoutMillis = OPENING) { shows(CONTINUE) }
        onAllNodes(hasText(CONTINUE) and hasClickAction()).onFirst().performClick()
        waitUntil(timeoutMillis = OPENING) { shows(TAKE_THE_AVERAGE) }
        onAllNodesWithText(ROLL_THE_HIT_DIE, useUnmergedTree = true).onFirst().performScrollTo()
        // The pointer taken off what it last pressed, so no tooltip stands in the picture.
        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
        keep(shot)
        val expected = listOf(true, true, true, true)

        // When
        val asked = listOf(TAKE_THE_AVERAGE, ROLL_THE_HIT_DIE).all { shows(it) }
        val thrown = thrownOn(ROLL_THE_HIT_DIE, thrownShot)
        waitUntil(timeoutMillis = OPENING) { !shows(ROLL_THE_HIT_DIE) }
        val actual = listOf(asked, thrown, shows(LEVEL_UP), shows(CHOOSING_HIT_POINTS).not())

        // Then
        assertEquals(expected, actual)
    }

    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    private fun inTheRest(width: Int, height: Int, shot: String) = runDesktopComposeUiTest(width, height, testTimeout = PLAYED) {
        // Given
        val saves = Files.createTempDirectory("saves")
        playedToTheShortRest(saves)
        setContent { Desktop(bundled, OneSeed("s10f"), saves, worker = DRAWING, speakers = { null }) }
        waitUntil(timeoutMillis = OPENING) { shows(CONTINUE) }
        onAllNodes(hasText(CONTINUE) and hasClickAction()).onFirst().performClick()
        waitUntil(timeoutMillis = OPENING) { shows(SPEND) }
        val expected = true

        // When
        val actual = thrownOn(SPEND, shot)

        // Then
        assertEquals(expected, actual)
    }

    /**
     * Whether pressing [option] throws the hero's Hit Die on the table, the clock held to the moment it lies at rest with
     * its pill, kept as [shot]; then let run on.
     */
    private fun DesktopComposeUiTest.thrownOn(option: String, shot: String): Boolean {
        onAllNodesWithText(option, substring = true, useUnmergedTree = true).onFirst().performScrollTo()
        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
        mainClock.autoAdvance = false
        onAllNodesWithText(option, substring = true, useUnmergedTree = true).onFirst().performClick()
        var thrown = false
        for (step in 0 until THROW_STEPS) {
            mainClock.advanceTimeBy(STEP_MILLIS)
            thrown = onAllNodes(hasContentDescription(HIT_DIE, substring = true)).fetchSemanticsNodes().isNotEmpty()
            if (thrown) break
        }
        // A tumble takes 800 milliseconds and the total rises for 600, then the die lies at rest with its pill for 1400.
        mainClock.advanceTimeBy(AT_REST_MILLIS)
        keep(shot)
        mainClock.autoAdvance = true
        return thrown
    }

    /**
     * The goblin ambush begun from seed s10f and answered as RestedOnDndTest's recorded run is, through the answer use
     * case the window wires, which keeps it under its autosave in [saves]: the hurt wizard to the camp's short rest.
     */
    private fun playedToTheShortRest(saves: Path) {
        val answer = AnswerDecisionService(AutosaveService(FileSaveStore(saves)))
        var session = when (val started = StartRunService(shippedAdventures(bundled), OneSeed("s10f"), autosave = null)(GOBLIN_AMBUSH, emptyMap())) {
            is Started.Playing -> started.session
            is Started.Refused -> error("The adventure is refused: ${started.issues}")
        }
        listOf(
            "srd52:pregen/wizard", "0", "done", "0", "decline", "weapon:srd52:item/dagger|rearguard:chief-1", "pass",
            "weapon:srd52:item/dagger|rearguard:chief-1", "pass", "deathSave", "done", "arcana", "srd52:spell/burning-hands",
            "srd52:spell/charm-person", "srd52:spell/burning-hands", "rest:short",
        ).forEach { option ->
            session = when (val answered = answer(session, Option.Id(option))) {
                is Answered.Next -> answered.session
                is Answered.Refused -> error("$option refused at ${session.pending?.id}: ${answered.reason.said}")
            }
        }
        check(session.pending?.id.orEmpty().startsWith("dnd5.5e:shortRest:")) { "Not at the short rest: ${session.pending?.id}" }
    }

    /**
     * The goblin ambush begun asking each time from seed u8a and answered as its recorded run is, through the answer use
     * case the window wires, which keeps it under its autosave in [saves]: the wizard pregen, the road, the find, the
     * fight, the spoils, the level's skill and two spells, to the level's Hit Points asked.
     */
    private fun playedToTheHitPoints(saves: Path) {
        val content = shippedAdventures(bundled)
        val answer = AnswerDecisionService(AutosaveService(FileSaveStore(saves)))
        var session = when (val started = StartRunService(content, OneSeed("u8a"), autosave = null)(GOBLIN_AMBUSH, mapOf(LEVEL_UP_HP to Option.Id("ask")))) {
            is Started.Playing -> started.session
            is Started.Refused -> error("The adventure is refused: ${started.issues}")
        }
        fun give(option: String) {
            session = when (val answered = answer(session, Option.Id(option))) {
                is Answered.Next -> answered.session
                is Answered.Refused -> error("$option refused at ${session.pending?.id}: ${answered.reason.said}")
            }
        }
        listOf("srd52:pregen/wizard", "0", "done", "0").forEach(::give)
        while (session.inAFight()) give(session.fightAnswer())
        listOf("done", "arcana", "srd52:spell/burning-hands", "srd52:spell/charm-person").forEach(::give)
        check(session.pending?.id.orEmpty().endsWith(":hitPoints")) { "Not at the level's Hit Points: ${session.pending?.id}" }
    }

    /** Whether the decision waited on is one of the fight's: any of the rule system's but a find's. */
    private fun Session.inAFight(): Boolean = pending?.id.orEmpty().let { it.startsWith("dnd5.5e:") && !it.startsWith("dnd5.5e:found:") }

    /** The first attack offered, else passing, else the first option that neither moves nor flees, as the recorded run answers. */
    private fun Session.fightAnswer(): String {
        val attack = choices.firstOrNull { it.title == "Attacks" }?.choices?.firstOrNull()?.option?.value
        val offered = pending?.options.orEmpty().map { it.id.value }
        return attack ?: if ("pass" in offered) "pass" else offered.first { it != "move" && it != "flee" }
    }

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.selected(option: String): Boolean? =
        onAllNodes(isSelectable() and hasText(option, substring = true)).fetchSemanticsNodes().single().config.getOrNull(SemanticsProperties.Selected)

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

        val GOBLIN_AMBUSH = PluginId.of("goblin-ambush")
        val LEVEL_UP_HP = SystemSetting.Id("levelUpHp")

        const val OLD_ROAD = "Ambush on the Old Road"
        const val ASK_EACH_TIME = "Ask each time"
        const val AVERAGE = "Average"
        const val CONTINUE = "Continue"
        const val TAKE_THE_AVERAGE = "Take the average (6)"
        const val ROLL_THE_HIT_DIE = "Roll the Hit Die"
        const val LEVEL_UP = "Level up!"
        const val CHOOSING_HIT_POINTS = "choosing Hit Points"
        const val SPEND = "Spend a Hit Die"
        const val HIT_DIE = "rolls the Hit Die."

        const val THROW_STEPS = 200
        const val STEP_MILLIS = 50L
        const val AT_REST_MILLIS = 1_500L
    }
}
