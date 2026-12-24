package com.yonatankarp.reroll.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.OREN
import com.yonatankarp.reroll.ui.fixtures.OREN_ASKED
import com.yonatankarp.reroll.ui.fixtures.OREN_IS_HIT
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkWhileShieldIsAsked
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * The fight on the road while the goblin chief's attack hits and the player is asked whether to cast Shield, as pictures
 * at a desktop's 1280 by 800 and a phone's 400 by 860, begun from the shelf so the game is drawn whole: the chief's attack
 * dashed to the one it hits, who is ringed; the wizard hit, the options under no heading, and Oren hit, under his name.
 * Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class ShieldOfferPicturesTest {
    @Test
    fun `shield asked of the wizard on a desktop`() = inADesktopWindow { pictured("fight-shield-desktop", aWalkWhileShieldIsAsked()) }

    @Test
    fun `shield asked of the wizard on a phone`() = onAPhone { pictured("fight-shield-phone", aWalkWhileShieldIsAsked()) }

    @Test
    fun `shield asked while oren is hit on a desktop`() =
        inADesktopWindow { pictured("fight-shield-ally-desktop", aWalkWhileShieldIsAsked(OREN, OREN_ASKED, OREN_IS_HIT)) }

    @Test
    fun `shield asked while oren is hit on a phone`() =
        onAPhone { pictured("fight-shield-ally-phone", aWalkWhileShieldIsAsked(OREN, OREN_ASKED, OREN_IS_HIT)) }

    private fun DesktopComposeUiTest.pictured(expected: String, walk: Session) {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(walk) }) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }
        // The pointer off whatever it last pressed, so no control is drawn as hovered.
        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
        waitForIdle()

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
