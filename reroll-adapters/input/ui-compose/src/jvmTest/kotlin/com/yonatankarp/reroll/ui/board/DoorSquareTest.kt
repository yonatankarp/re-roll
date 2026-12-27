package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// A door alone in the middle square of a bare board three squares down, told apart by its shape: the slab across a shut
// one, a lock ringed on a locked one, two leaves swung up on an open one, kept to its own square; and run down the
// doorway where the wall is above and below it.
@OptIn(ExperimentalTestApi::class)
class DoorSquareTest {
    private val scheme = Scheme.Light

    /** What is drawn at the points of the door's square, each a share across and down it, for the door of [kind]. */
    private fun ComposeUiTest.drawnAt(kind: Combat.Board.Ground.Kind, vararg points: Pair<Float, Float>, walled: Boolean = false): List<Color> {
        val door = Combat.Square(0, 1)
        val walls = if (walled) setOf(Combat.Square(0, 0), Combat.Square(0, 2)) else emptySet()
        val board = Combat.Board(1, 3, null, walls, listOf(Combat.Board.Ground(door, kind)), emptySet())
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY)) {
                Canvas(Modifier.size(SQUARE, SQUARE * 3).testTag(TAG)) { drawBoard(board, null, Framing.View(size.width, Offset.Zero), scheme) }
            }
        }
        val drawn = onNodeWithTag(TAG).captureToImage().toPixelMap()
        val side = drawn.width
        return points.map { (across, down) -> drawn[(side * across).toInt(), side + (side * down).toInt()] }
    }

    private fun Color.near(other: Color): Boolean =
        abs(red - other.red) < CLOSE && abs(green - other.green) < CLOSE && abs(blue - other.blue) < CLOSE

    @Test
    fun `a shut door is a slab of wood across its square`() = inADesktopWindow {
        // Given
        val expected = listOf(true, true)

        // When
        val actual = drawnAt(Combat.Board.Ground.Kind.ClosedDoor, MIDDLE, LEFT_OF_MIDDLE).map { it.near(scheme.brassDeep) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a locked door is the slab with a lock ringed in ink on it`() = inADesktopWindow {
        // Given
        val expected = listOf(true, true, false)

        // When
        val (ring, slab, middle) = drawnAt(Combat.Board.Ground.Kind.LockedDoor, ON_THE_LOCK, LEFT_OF_MIDDLE, MIDDLE)
        val actual = listOf(ring.near(scheme.ink), slab.near(scheme.brassDeep), middle.near(scheme.brassDeep))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open door is two leaves swung up out of its doorway`() = inADesktopWindow {
        // Given
        val expected = listOf(true, true, false)

        // When
        val actual = drawnAt(Combat.Board.Ground.Kind.OpenDoor, UP_FROM_THE_HINGE, UP_FROM_THE_OTHER_HINGE, LEFT_OF_MIDDLE)
            .map { it.near(scheme.brassDeep) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open door draws nothing on the square beyond its doorway`() = inADesktopWindow {
        // Given
        val expected = false

        // When
        val actual = drawnAt(Combat.Board.Ground.Kind.OpenDoor, ABOVE_THE_HINGE).single().near(scheme.brassDeep)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door in a wall running down is a slab down its square`() = inADesktopWindow {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = drawnAt(Combat.Board.Ground.Kind.ClosedDoor, ABOVE_MIDDLE, LEFT_OF_MIDDLE, walled = true).map { it.near(scheme.brassDeep) }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val TAG = "door"
        val SQUARE = 48.dp
        const val DENSITY = 4f

        val MIDDLE = 0.5f to 0.5f
        val LEFT_OF_MIDDLE = 0.2f to 0.5f
        val ABOVE_MIDDLE = 0.5f to 0.2f

        /** On the lock's ring, right of the middle. */
        val ON_THE_LOCK = 0.64f to 0.5f

        /** Just right of the hinge on the left edge, a quarter of the square up from the middle. */
        val UP_FROM_THE_HINGE = 0.02f to 0.25f

        /** Just left of the hinge on the right edge, a quarter of the square up from the middle. */
        val UP_FROM_THE_OTHER_HINGE = 0.98f to 0.25f

        /** Just right of the left edge, a quarter of a square into the square above. */
        val ABOVE_THE_HINGE = 0.02f to -0.25f

        /** How near a pixel's channels are to a colour to be it, antialiasing aside. */
        const val CLOSE = 0.04f
    }
}
