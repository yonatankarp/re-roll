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
import com.yonatankarp.reroll.ui.fixtures.aWalkFrom
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * The fight on the road fought from u8a with the first attack each turn offers, as the old game recorded it, begun from the
 * shelf so the game is drawn whole, as pictures at a desktop's 1280 by 800 and a phone's 400 by 860: the second round
 * played over the board held as it stood before it, Tobin's battleaxe landing on the chief, whose ring drains from what
 * the wizard's dagger left him only now; and the wizard's shortbow felling the chief, the fight it ended held on the page
 * while Victory is told across it. Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class HeldFightPicturesTest {
    @Test
    fun `the battleaxe landing on the chief over the round held on a desktop`() = inADesktopWindow { played("cue-held-desktop", aWalkFrom("combat-struck", "combat-round-two"), THE_BATTLEAXE_LANDING) }

    @Test
    fun `the battleaxe landing on the chief over the round held on a phone`() = onAPhone { played("cue-held-phone", aWalkFrom("combat-struck", "combat-round-two"), THE_BATTLEAXE_LANDING) }

    @Test
    fun `victory told over the fight the shortbow ended on a desktop`() = inADesktopWindow { played("cue-victory-desktop", aWalkFrom("combat-round-two", "combat-won"), VICTORY_TOLD) }

    @Test
    fun `victory told over the fight the shortbow ended on a phone`() = onAPhone { played("cue-victory-phone", aWalkFrom("combat-round-two", "combat-won"), VICTORY_TOLD) }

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

    private fun DesktopComposeUiTest.played(expected: String, walk: Session, after: Long) {
        // Given
        begun(walk)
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

    private companion object {
        /** Into the battleaxe's blow, after two turns passing, Bram's spell and both attacks, in milliseconds. */
        const val THE_BATTLEAXE_LANDING = 250L + 450L + 900L + 250L + 900L + 300L

        /** Into Victory, after the shot, the wound and the chief going down, in milliseconds. */
        const val VICTORY_TOLD = 900L + 650L + 700L + 600L
    }
}
