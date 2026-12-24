package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The board of the fight on the road in its second round, as the old game recorded it from u8a, with Tobin brought back
// or the chief's attack lost played over it, neither of which the shipped fight brings about.
@OptIn(ExperimentalTestApi::class)
class RoseAndLostCuesTest {
    private val readOut = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and
        SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    private fun ComposeUiTest.playing(cue: Cue, still: Boolean = false) {
        mainClock.autoAdvance = false
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-round-two"))).copy(cues = listOf(cue)), still = still) }
        mainClock.advanceTimeBy(A_MOMENT)
    }

    private fun ComposeUiTest.readOnce(): List<String> = onAllNodes(readOut).fetchSemanticsNodes().flatMap { it.config[SemanticsProperties.ContentDescription] }

    private fun ComposeUiTest.shown(text: String): Int = onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun ComposeUiTest.glows(): Int = onAllNodesWithTag(RISING).fetchSemanticsNodes().size

    @Test
    fun `an attack lost is told across the board by whose it was`() = inADesktopWindow {
        // Given
        val expected = 1

        // When
        playing(THE_CHIEFS_ATTACK_LOST)
        val actual = shown("Goblin Chief's attack is lost")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack lost is read out once in the systems words`() = inADesktopWindow {
        // Given
        val expected = listOf(THE_CHIEFS_ATTACK_LOST.said)

        // When
        playing(THE_CHIEFS_ATTACK_LOST)
        val actual = readOnce()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one brought back glows and is told across the board as rising, with no heals points`() = inADesktopWindow {
        // Given
        val expected = Triple(1, 1, 0)

        // When
        playing(TOBIN_ROSE)
        val actual = Triple(glows(), shown("Tobin rises"), shown("+1"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one brought back is read out once in the systems words`() = inADesktopWindow {
        // Given
        val expected = listOf(TOBIN_ROSE.said)

        // When
        playing(TOBIN_ROSE)
        val actual = readOnce()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with less motion one brought back is told with no glow`() = inADesktopWindow {
        // Given
        val expected = 0 to 1

        // When
        playing(TOBIN_ROSE, still = true)
        val actual = glows() to shown("Tobin rises")

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val TOBIN_ROSE = Cue.Rose(ActorId("companion-1"), "Tobin is revived.", 0.1f)
        val THE_CHIEFS_ATTACK_LOST = Cue.Lost(ActorId("rearguard:chief-1"), "Goblin Chief's attack with Scimitar is lost: Tobin is down.")
        const val A_MOMENT = 100L
    }
}
