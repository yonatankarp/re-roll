package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// The token of someone whose looks no picture shows, a plain head and shoulders in parchment on the side's colour, on
// the board and in the turn order; a fighter that only has no picture keeps its initials.
@OptIn(ExperimentalTestApi::class)
class SilhouetteTokenTest {
    private fun theMiller(silhouette: Boolean) =
        Combat.Fighter(ActorId("bridge:ogre-1"), MILLER, Combat.Side.Enemy, false, emptyList(), null, null, silhouette = silhouette)

    private fun ComposeUiTest.tokenOf(fighter: Combat.Fighter, size: Dp): PixelMap {
        setContent { BookTheme { Token(fighter, null, size, Modifier.testTag(TAG)) } }
        return onNodeWithTag(TAG).captureToImage().toPixelMap()
    }

    private fun ComposeUiTest.initialsDrawn(): Int = onAllNodesWithText(initials(MILLER), useUnmergedTree = true).fetchSemanticsNodes().size

    private fun Color.isParchment(): Boolean = Scheme.Light.parchment.let { abs(red - it.red) < CLOSE && abs(green - it.green) < CLOSE && abs(blue - it.blue) < CLOSE }

    /** How much of its width the token draws in parchment, at [down] of its height. */
    private fun PixelMap.parchmentAcross(down: Float): Float = (0 until width).count { this[it, (height * down).toInt()].isParchment() } / width.toFloat()

    /** How much of the disc inside its ring the token draws in parchment, [size] across. */
    private fun PixelMap.parchmentShare(size: Dp): Double {
        val radius = width / 2.0 * ((size - Battle.tokenRing * 2) / size)
        return (0 until width).sumOf { x -> (0 until height).count { y -> this[x, y].isParchment() } } / (PI * radius * radius)
    }

    @Test
    fun `someone drawn as a silhouette shows a head over wider shoulders and no initials, still read out by their name`() = inADesktopWindow {
        // Given
        val expected = listOf(true, true, true, 0, 1)

        // When
        val drawn = tokenOf(theMiller(silhouette = true), ON_THE_BOARD)
        val head = drawn.parchmentAcross(HEAD)
        val actual = listOf(
            head > 0f,
            drawn.parchmentAcross(NECK) < head,
            drawn.parchmentAcross(SHOULDERS) > head,
            initialsDrawn(),
            onAllNodes(hasContentDescription(MILLER)).fetchSemanticsNodes().size,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that only has no picture shows its initials`() = inADesktopWindow {
        // Given
        val expected = 1

        // When
        tokenOf(theMiller(silhouette = false), ON_THE_BOARD)
        val actual = initialsDrawn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a silhouette fills a third or so of the disc on the board`() = inADesktopWindow {
        // Given
        val expected = true

        // When
        val share = tokenOf(theMiller(silhouette = true), ON_THE_BOARD).parchmentShare(ON_THE_BOARD)
        val actual = share in A_THIRD_OR_SO

        // Then
        assertEquals(expected, actual, "the silhouette fills $share of the disc")
    }

    @Test
    fun `a silhouette fills a third or so of the disc in the turn order`() = inADesktopWindow {
        // Given
        val expected = true

        // When
        val share = tokenOf(theMiller(silhouette = true), Battle.orderToken).parchmentShare(Battle.orderToken)
        val actual = share in A_THIRD_OR_SO

        // Then
        assertEquals(expected, actual, "the silhouette fills $share of the disc")
    }

    private companion object {
        const val MILLER = "Mill Keeper"
        const val TAG = "token"
        val ON_THE_BOARD = 96.dp

        /** How far down a token its head, its neck and its shoulders are looked for. */
        const val HEAD = 0.4f
        const val NECK = 0.61f
        const val SHOULDERS = 0.8f

        val A_THIRD_OR_SO = 0.28..0.42

        /** How near a pixel's channels are to parchment to be it, antialiasing aside. */
        const val CLOSE = 0.06f
    }
}
