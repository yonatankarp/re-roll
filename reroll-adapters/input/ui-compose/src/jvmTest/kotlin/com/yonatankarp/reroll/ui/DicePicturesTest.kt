package com.yonatankarp.reroll.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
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
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.fixtures.A_CRITICAL_DAGGER
import com.yonatankarp.reroll.ui.fixtures.A_DAGGER_WITH_ADVANTAGE
import com.yonatankarp.reroll.ui.fixtures.A_FUMBLED_DAGGER
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aThrowInTheFight
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * The wizard's dagger thrown at the goblin chief in the fight on the road as recorded, its d20 come to rest on the
 * board, its total risen out of the roll with the sum beside it and the DM's line on the pill under it, as pictures at a desktop's 1280 by 800 and a phone's 400 by 860: landing on
 * 13, a hit; on 20, gilt; on 1, dark; thrown with Advantage, the die set aside faint beside the one kept; and where the
 * system asks for less motion, at rest from its first frames; and a Hit Die, a d8 come to rest on 5 with what was
 * added; and the dagger's face still counting up to its total. Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class DicePicturesTest {
    @Test
    fun `a d20 thrown on a desktop`() = inADesktopWindow { pictured("dice-thrown-desktop", THE_DAGGER_THROWN) }

    @Test
    fun `a d20 thrown on a phone`() = onAPhone { pictured("dice-thrown-phone", THE_DAGGER_THROWN) }

    @Test
    fun `a d20 landing on its highest face on a desktop`() = inADesktopWindow { pictured("dice-highest-desktop", A_CRITICAL_DAGGER) }

    @Test
    fun `a d20 landing on its highest face on a phone`() = onAPhone { pictured("dice-highest-phone", A_CRITICAL_DAGGER) }

    @Test
    fun `a d20 landing on its lowest face on a desktop`() = inADesktopWindow { pictured("dice-lowest-desktop", A_FUMBLED_DAGGER) }

    @Test
    fun `a d20 landing on its lowest face on a phone`() = onAPhone { pictured("dice-lowest-phone", A_FUMBLED_DAGGER) }

    @Test
    fun `two d20s thrown with advantage on a desktop`() = inADesktopWindow { pictured("dice-advantage-desktop", A_DAGGER_WITH_ADVANTAGE) }

    @Test
    fun `two d20s thrown with advantage on a phone`() = onAPhone { pictured("dice-advantage-phone", A_DAGGER_WITH_ADVANTAGE) }

    @Test
    fun `a d20 thrown with less motion on a desktop`() = inADesktopWindow { pictured("dice-still-desktop", THE_DAGGER_THROWN, still = true) }

    @Test
    fun `a d20 thrown with less motion on a phone`() = onAPhone { pictured("dice-still-phone", THE_DAGGER_THROWN, still = true) }

    @Test
    fun `a d20 counting up to its total on a desktop`() = inADesktopWindow { pictured("dice-counting-desktop", THE_DAGGER_THROWN, at = COUNTING) }

    @Test
    fun `a d20 counting up to its total on a phone`() = onAPhone { pictured("dice-counting-phone", THE_DAGGER_THROWN, at = COUNTING) }

    @Test
    fun `a hit die thrown on a desktop`() = inADesktopWindow { pictured("dice-hit-die-desktop", A_HIT_DIE) }

    @Test
    fun `a hit die thrown on a phone`() = onAPhone { pictured("dice-hit-die-phone", A_HIT_DIE) }

    private fun ComposeUiTest.pictured(expected: String, roll: Roll, still: Boolean = false, at: Long = AT_REST) {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(aThrowInTheFight(listOf(roll))) }, still = still) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
        mainClock.autoAdvance = false
        // The dagger thrown by its number key, the first of the turn's actions.
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        mainClock.advanceTimeBy(if (still) FIRST_FRAMES else at)
        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
        mainClock.advanceTimeByFrame()

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private companion object {
        /** Long enough for the page to come, the die to come to rest and its total to rise, well before it is put away, in milliseconds. */
        const val AT_REST = 1_500L

        /** The die at rest, its face counting up to its total, in milliseconds. */
        const val COUNTING = 1_220L

        /** The first frames after the answer, in milliseconds. */
        const val FIRST_FRAMES = 100L
    }
}

/** The hero's Hit Die rolled, a d8 on 5 with 2 added, thrown in the dagger's place. */
private val A_HIT_DIE = THE_DAGGER_THROWN.copy(label = "Hit Die", math = "5 + 2 = 7", outcome = Roll.Outcome.None, kept = Roll.Kept(8, 5), bonus = 2, verdict = Roll.Verdict.Told, said = "Corin Vale rolls the Hit Die.")
