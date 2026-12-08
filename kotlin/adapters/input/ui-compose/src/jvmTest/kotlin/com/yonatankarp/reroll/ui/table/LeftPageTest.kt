package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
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
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.boundsOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.tagged
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals

// The left page of a desktop's open book, which holds the painting cut to fill it, or whole above the scene's title
// where filling it would enlarge the painting past what stays sharp: about 507 by 768 dp with no bar above it.
@OptIn(ExperimentalTestApi::class)
class LeftPageTest {
    @Test
    fun `a painting filling the left page would enlarge past sharp is shown whole above the scene's title`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", picture = ROAD_PAINTING)) }
        val expected = listOf(1, 0, 1)

        // When
        val whole = onNodeWithTag(WHOLE_PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val captioned = if (whole.bottom <= boundsOf(THE_ROAD_TITLE).top) 1 else 0
        val actual = listOf(tagged(WHOLE_PAINTING), tagged(PAINTING), captioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cover that fills the left page at one pixel to a dp is shown whole on a screen of two`() = onADenseScreen {
        // Given
        setContent { CompositionLocalProvider(LocalDensity provides Density(DENSITY)) { aPlay(theOldRoadAt("fight")) } }
        val expected = 1 to 0

        // When
        val actual = tagged(WHOLE_PAINTING) to tagged(PAINTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wide painting that would fill the page's height only enlarged past sharp is shown whole`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", picture = ImageBitmap(LONG_SIDE, SHORT_SIDE))) }
        val expected = 1 to 0

        // When
        val actual = tagged(WHOLE_PAINTING) to tagged(PAINTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tall painting shown whole fits the left page with the scene's title under it`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", picture = ImageBitmap(TALL_WIDTH, TALL_HEIGHT))) }
        val expected = listOf(true, true, true)

        // When
        val window = onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val whole = onNodeWithTag(WHOLE_PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val caption = boundsOf(THE_ROAD_TITLE)
        val actual = listOf(whole.bottom <= caption.top, caption.bottom <= window.bottom, caption.bottom > caption.top)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a painting shown whole is enlarged no more than half again in the screen's pixels`() = onADenseScreen {
        // Given
        setContent { CompositionLocalProvider(LocalDensity provides Density(DENSITY)) { aPlay(theOldRoadAt("road", picture = ROAD_PAINTING)) } }
        val expected = true

        // When
        val whole = onNodeWithTag(WHOLE_PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val actual = (whole.right - whole.left).value * DENSITY <= ceil(ROAD_PAINTING.width * HALF_AGAIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending's title is shown once when its painting is shown whole`() = onADenseScreen {
        // Given
        setContent { CompositionLocalProvider(LocalDensity provides Density(DENSITY)) { aPlay(theOldRoadAt("safe-road", picture = SAFE_ROAD_PAINTING)) } }
        val expected = 1 to 1

        // When
        val actual = tagged(WHOLE_PAINTING) to onAllNodesWithText(THE_ROAD_IS_SAFE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    /** A desktop window of 1280 by 800 dp on a screen of two pixels to a dp. */
    private fun onADenseScreen(test: DesktopComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(DENSE_WIDTH, DENSE_HEIGHT) { test() }

    private companion object {
        const val DENSITY = 2f
        const val DENSE_WIDTH = 2560
        const val DENSE_HEIGHT = 1600

        /** How much a painting may be enlarged and stay sharp, to the whole pixel it is drawn to. */
        const val HALF_AGAIN = 1.5f

        /**
         * A wide painting's sides: it would fill the page's height only enlarged nearly twice, though it is far wider
         * than the page; turned on its side, it would fill the page enlarged little more than once.
         */
        const val LONG_SIDE = 1400
        const val SHORT_SIDE = 400

        /** A tall painting's sides: filling the page would enlarge it to the page's width, past half again. */
        const val TALL_WIDTH = 300
        const val TALL_HEIGHT = 600

        /** The title of the ending where the road is made safe, which also names its scene. */
        const val THE_ROAD_IS_SAFE = "The Road Is Safe"
    }
}
