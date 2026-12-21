package com.yonatankarp.reroll.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkThroughTheCues
import com.yonatankarp.reroll.ui.fixtures.aWalkUpToTheFight
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * The fight on the road as the old game recorded it once the goblin warrior fell asleep, begun from the shelf so the
 * game is drawn whole, as pictures at a desktop's 1280 by 800 and a phone's 400 by 860: each token's health ring and the
 * warrior's badges, prone and incapacitated; what the answer brought about played over the board, the goblin warrior's
 * die landing between it and the wizard with its miss over him, and the chief's wound rising from him; and the plate of
 * the goblins as the party first sees them. Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class CuesPicturesTest {
    @Test
    fun `the goblins hurt and asleep on a desktop`() = inADesktopWindow { pictured("fight-gained-desktop", aWalkInTheFight("combat-gained")) }

    @Test
    fun `the goblins hurt and asleep on a phone`() = onAPhone { pictured("fight-gained-phone", aWalkInTheFight("combat-gained")) }

    @Test
    fun `the goblin warriors shot landing between it and the wizard on a desktop`() = inADesktopWindow { played("cue-shot-desktop", THE_SHOT_LANDED) }

    @Test
    fun `the goblin warriors shot landing between it and the wizard on a phone`() = onAPhone { played("cue-shot-phone", THE_SHOT_LANDED) }

    @Test
    fun `the chiefs wound rising from him on a desktop`() = inADesktopWindow { played("cue-hurt-desktop", THE_WOUND_RISING) }

    @Test
    fun `the goblins first seen on a desktop`() = inADesktopWindow { sighted("first-sight-desktop") }

    @Test
    fun `the goblins first seen on a phone`() = onAPhone { sighted("first-sight-phone") }

    private fun DesktopComposeUiTest.begun(walk: Session) {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(walk) }) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
    }

    private fun DesktopComposeUiTest.pointerAway() {
        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
    }

    private fun DesktopComposeUiTest.pictured(expected: String, walk: Session) {
        // Given
        begun(walk)
        pointerAway()
        waitForIdle()

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private fun DesktopComposeUiTest.played(expected: String, after: Long) {
        // Given
        begun(aWalkThroughTheCues())
        mainClock.autoAdvance = false
        // The turn's first action taken by its number key, the cues of what it brought about then played.
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        mainClock.advanceTimeBy(after)
        pointerAway()
        mainClock.advanceTimeByFrame()

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private fun DesktopComposeUiTest.sighted(expected: String) {
        // Given
        begun(aWalkUpToTheFight())
        onNodeWithText(TAKE_THE_HILL_PATH, substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(FOES_APPEAR).fetchSemanticsNodes().isNotEmpty() }
        pointerAway()
        waitForIdle()

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private companion object {
        /** Into the first cue, the warrior's die come down and its miss shown, in milliseconds. */
        const val THE_SHOT_LANDED = 800L

        /** Into the last cue, the chief's wound, in milliseconds. */
        const val THE_WOUND_RISING = 3_400L

        const val TAKE_THE_HILL_PATH = "Take the hill path"
        const val FOES_APPEAR = "Foes appear"
    }
}
