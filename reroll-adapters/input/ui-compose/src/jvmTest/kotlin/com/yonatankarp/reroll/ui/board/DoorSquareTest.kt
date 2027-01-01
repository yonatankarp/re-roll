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

// A door in the middle row of a bare board three squares down, one square wide or two, told apart by its shape: the slab
// outlined across a shut one, a lock ringed on a locked one, a leaf swung up at each end of an open one with the faint
// arc it swung through, kept to its own square; and run down the doorway where the wall is above and below it.
@OptIn(ExperimentalTestApi::class)
class DoorSquareTest {
    private val scheme = Scheme.Light

    /**
     * What is drawn at the points of the door's first square, each a share across and down it, for the door of [kind]:
     * one square wide, or [wide] two, its doorway [walled] above and below.
     */
    private fun ComposeUiTest.drawnAt(
        kind: Combat.Board.Ground.Kind,
        vararg points: Pair<Float, Float>,
        walled: Boolean = false,
        wide: Boolean = false,
    ): List<Color> {
        val columns = if (wide) 2 else 1
        val door = (0 until columns).map { Combat.Board.Ground(Combat.Square(it, 1), kind) }
        val walls = if (walled) setOf(Combat.Square(0, 0), Combat.Square(0, 2)) else emptySet()
        val board = Combat.Board(columns, 3, null, walls, door, emptySet())
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY)) {
                Canvas(Modifier.size(SQUARE * columns, SQUARE * 3).testTag(TAG)) { drawBoard(board, null, Framing.View(size.height / 3, Offset.Zero), scheme) }
            }
        }
        val drawn = onNodeWithTag(TAG).captureToImage().toPixelMap()
        val side = drawn.height / 3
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
    fun `a shut door's slab is outlined in ink`() = inADesktopWindow {
        // Given
        val expected = true

        // When
        val actual = drawnAt(Combat.Board.Ground.Kind.ClosedDoor, ON_THE_SLABS_EDGE).single().near(scheme.ink)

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
    fun `an open door is a leaf swung up at each end of its doorway`() = inADesktopWindow {
        // Given
        val expected = listOf(true, true, false, false)

        // When
        val actual = drawnAt(Combat.Board.Ground.Kind.OpenDoor, ON_THE_LEFT_LEAF, ON_THE_RIGHT_LEAF, IN_THE_DOORWAY, BELOW_THE_LEFT_HINGE)
            .map { it.near(scheme.brassDeep) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open door shows the arc its leaf swung through, fainter than the leaf`() = inADesktopWindow {
        // Given
        val expected = listOf(false, false)

        // When
        val swing = drawnAt(Combat.Board.Ground.Kind.OpenDoor, ON_THE_SWING).single()
        val actual = listOf(swing.near(scheme.parchment), swing.near(scheme.brassDeep))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open door draws nothing on the square beyond its doorway`() = inADesktopWindow {
        // Given
        val expected = false

        // When
        val actual = drawnAt(Combat.Board.Ground.Kind.OpenDoor, ABOVE_THE_LEFT_LEAF).single().near(scheme.brassDeep)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an open gate two squares wide hangs a leaf at its outer end and none where its squares meet`() = inADesktopWindow {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = drawnAt(Combat.Board.Ground.Kind.OpenDoor, ON_THE_LEFT_LEAF, ON_THE_RIGHT_LEAF, wide = true).map { it.near(scheme.brassDeep) }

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

        /** On the top edge of a shut door's slab, a quarter of a square thick across the middle. */
        val ON_THE_SLABS_EDGE = 0.5f to 0.37f

        /** On the lock's ring, right of the middle. */
        val ON_THE_LOCK = 0.64f to 0.5f

        /** Inside the leaf swung up from the hinge on the left edge, a quarter of the square up from the middle. */
        val ON_THE_LEFT_LEAF = 0.13f to 0.25f

        /** Inside the leaf swung up from the hinge on the right edge, a quarter of the square up from the middle. */
        val ON_THE_RIGHT_LEAF = 0.87f to 0.25f

        /** Halfway round the left leaf's swing, half a square from its hinge. */
        val ON_THE_SWING = 0.354f to 0.146f

        /** In the doorway, below where the leaves meet when shut. */
        val IN_THE_DOORWAY = 0.4f to 0.6f

        /** In the doorway below the left hinge, where no leaf hangs. */
        val BELOW_THE_LEFT_HINGE = 0.13f to 0.75f

        /** A quarter of a square into the square above, over the left leaf. */
        val ABOVE_THE_LEFT_LEAF = 0.13f to -0.25f

        /** How near a pixel's channels are to a colour to be it, antialiasing aside. */
        const val CLOSE = 0.04f
    }
}
