package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.ui.fixtures.ROAD_PAINTING
import com.yonatankarp.reroll.ui.fixtures.SAFE_ROAD_PAINTING
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_TITLE
import com.yonatankarp.reroll.ui.fixtures.boundsOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.tagged
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.thePageAlone
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals

// The left page of a desktop's open book, which holds the painting in its plate, cut to fill it, or cut short of it
// where filling it would enlarge the painting past what stays sharp: about 480 by 526 dp inside its frame, with the
// party under it; the scene's title heads the right page.
@OptIn(ExperimentalTestApi::class)
class LeftPageTest {
    @Test
    fun `a painting filling the left page would enlarge past sharp is cut short of it beside the scene's title`() = inADesktopWindow {
        // Given
        setContent { thePageAlone(theOldRoadAt("road", picture = ROAD_PAINTING)) }
        val expected = listOf(1, 0, 1)

        // When
        val sharp = onNodeWithTag(SHARP_PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val beside = if (sharp.right <= boundsOf(THE_ROAD_TITLE).left) 1 else 0
        val actual = listOf(tagged(SHARP_PAINTING), tagged(PAINTING), beside)

        // Then
        assertEquals(expected, actual)
    }

    // Shown whole across the page, the old road would be about 480 by 268; cut as far as it stays sharp, it is as tall
    // as half again its own height.
    @Test
    fun `a wide painting cut short of the left page is taller than it would be shown whole across it`() = inADesktopWindow {
        // Given
        setContent { thePageAlone(theOldRoadAt("road", picture = ROAD_PAINTING)) }
        val expected = true

        // When
        val sharp = onNodeWithTag(SHARP_PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val wholeHeight = (sharp.right - sharp.left).value * ROAD_PAINTING.height / ROAD_PAINTING.width
        val actual = (sharp.bottom - sharp.top).value > wholeHeight

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cover that fills the left page at one pixel to a dp is cut short of it on a screen of two`() = onADenseScreen {
        // Given
        setContent { CompositionLocalProvider(LocalDensity provides Density(DENSITY)) { thePageAlone(theOldRoadAt("fight")) } }
        val expected = 1 to 0

        // When
        val actual = tagged(SHARP_PAINTING) to tagged(PAINTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wide painting that would fill the page's height only enlarged past sharp is cut short of it`() = inADesktopWindow {
        // Given
        setContent { thePageAlone(theOldRoadAt("road", picture = ImageBitmap(LONG_SIDE, SHORT_SIDE))) }
        val expected = 1 to 0

        // When
        val actual = tagged(SHARP_PAINTING) to tagged(PAINTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a painting cut short of the left page fills its plate to every edge, cropped rather than shrunk inside it`() = inADesktopWindow {
        // Given
        setContent { thePageAlone(theOldRoadAt("road", picture = aPaintingAllOf(Color.Red, LONG_SIDE, SHORT_SIDE))) }
        waitForIdle()
        val expected = List(EDGES) { Color.Red }

        // When
        val drawn = onNodeWithTag(SHARP_PAINTING, useUnmergedTree = true).captureToImage().toPixelMap()
        val actual = listOf(
            drawn[drawn.width / 2, INSIDE],
            drawn[drawn.width / 2, drawn.height - 1 - INSIDE],
            drawn[INSIDE, drawn.height / 2],
            drawn[drawn.width - 1 - INSIDE, drawn.height / 2],
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tall painting cut short of the left page fits it`() = inADesktopWindow {
        // Given
        setContent { thePageAlone(theOldRoadAt("road", picture = ImageBitmap(TALL_WIDTH, TALL_HEIGHT))) }
        val expected = listOf(true, true, true)

        // When
        val window = onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val sharp = onNodeWithTag(SHARP_PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val actual = listOf(sharp.top >= window.top, sharp.bottom <= window.bottom, sharp.bottom > sharp.top)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a painting cut short of the left page is enlarged no more than half again either way in the screen's pixels`() = onADenseScreen {
        // Given
        setContent { CompositionLocalProvider(LocalDensity provides Density(DENSITY)) { thePageAlone(theOldRoadAt("road", picture = ROAD_PAINTING)) } }
        val expected = true to true

        // When
        val sharp = onNodeWithTag(SHARP_PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val actual = ((sharp.right - sharp.left).value * DENSITY <= ceil(ROAD_PAINTING.width * HALF_AGAIN)) to
            ((sharp.bottom - sharp.top).value * DENSITY <= ceil(ROAD_PAINTING.height * HALF_AGAIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending's title is shown once when its painting is cut short of the page`() = onADenseScreen {
        // Given
        setContent { CompositionLocalProvider(LocalDensity provides Density(DENSITY)) { thePageAlone(theOldRoadAt("safe-road", picture = SAFE_ROAD_PAINTING)) } }
        val expected = 1 to 1

        // When
        val actual = tagged(SHARP_PAINTING) to onAllNodesWithText(THE_ROAD_IS_SAFE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    /** A painting of [width] by [height] pixels, every one of them [colour]. */
    private fun aPaintingAllOf(colour: Color, width: Int, height: Int) = ImageBitmap(width, height).also {
        Canvas(it).drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { color = colour })
    }

    /** A desktop window of 1280 by 800 dp on a screen of two pixels to a dp. */
    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    private fun onADenseScreen(test: DesktopComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(DENSE_WIDTH, DENSE_HEIGHT) { test() }

    private companion object {
        const val DENSITY = 2f
        const val DENSE_WIDTH = 2560
        const val DENSE_HEIGHT = 1600

        /** How much a painting may be enlarged and stay sharp, to the whole pixel it is drawn to. */
        const val HALF_AGAIN = 1.5f

        /** A painting's four edges, and how many pixels in from each one it is looked at. */
        const val EDGES = 4
        const val INSIDE = 2

        /**
         * A wide painting's sides: it would fill the page's height only enlarged past half again, though it is far
         * wider than the page; turned on its side, it would fill the page enlarged less than half again.
         */
        const val LONG_SIDE = 1400
        const val SHORT_SIDE = 330

        /** A tall painting's sides: filling the page would enlarge it to the page's width, past half again. */
        const val TALL_WIDTH = 300
        const val TALL_HEIGHT = 600

        /** The title of the ending where the road is made safe, which also names its scene. */
        const val THE_ROAD_IS_SAFE = "The Road Is Safe"
    }
}
