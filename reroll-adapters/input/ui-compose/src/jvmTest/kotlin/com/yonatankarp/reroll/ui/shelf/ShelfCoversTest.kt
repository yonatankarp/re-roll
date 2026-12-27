package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.unit.DpRect
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_PAINTING
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

// The old road, whose cover is read, beside the lighthouse, which has none: the old road's cover is its card's whole
// ground, its words on a veil at the foot; the lighthouse's card is its plate over its words on the card itself.
@OptIn(ExperimentalTestApi::class)
class ShelfCoversTest {
    @Test
    fun `a cover fills its whole card on a desktop`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(anOldRoadBesideTheLighthouse(), WidthClass.Desktop, {}, {}, {}, {}) } }
        val expected = tenths(cardAt(THE_OLD_ROAD))

        // When
        val actual = tenths(drawn(COVER).single())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cover fills its whole card on a phone`() = onAPhone {
        // Given
        setContent { BookTheme { Shelf(anOldRoadBesideTheLighthouse(), WidthClass.Phone, {}, {}, {}, {}) } }
        val expected = tenths(cardAt(THE_OLD_ROAD))

        // When
        val actual = tenths(drawn(COVER).single())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the words over a cover stand on a veil across the cards foot`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(anOldRoadBesideTheLighthouse(), WidthClass.Desktop, {}, {}, {}, {}) } }
        val card = tenths(cardAt(THE_OLD_ROAD))
        val expected = listOf(card[LEFT], card[RIGHT], card[BOTTOM])

        // When
        val veil = tenths(drawn(SCRIM).single())
        val actual = listOf(veil[LEFT], veil[RIGHT], veil[BOTTOM])

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card without a cover has no picture and no veil`() = onAPhone {
        // Given
        setContent { BookTheme { Shelf(ShelfScreen.Listed(listOf(cardOf(THE_LIGHTHOUSE))), WidthClass.Phone, {}, {}, {}, {}) } }
        val expected = 0 to 0

        // When
        val actual = drawn(COVER).size to drawn(SCRIM).size

        // Then
        assertEquals(expected, actual)
    }

    // A cover all black shows through the veil as the veil laid over black, beside the words, inside the veil's margin.
    @Test
    fun `the veil over a cover is the pages vellum laid thin`() = inADesktopWindow {
        // Given
        val black = ImageBitmap(BLACK_SIDE, BLACK_SIDE).also { Canvas(it).drawRect(Rect(Offset.Zero, Size(BLACK_SIDE.toFloat(), BLACK_SIDE.toFloat())), Paint()) }
        setContent { BookTheme { Shelf(anOldRoadBesideTheLighthouse(black), WidthClass.Desktop, {}, {}, {}, {}) } }
        val expected = Scheme.Light.scrim.compositeOver(Color.Black).channels()

        // When
        waitForIdle()
        val veil = onNode(hasTestTag(SCRIM), useUnmergedTree = true).captureToImage().toPixelMap()
        val actual = veil[WITHIN_MARGIN, WITHIN_MARGIN].channels().zip(expected) { drawn, blended -> if (abs(drawn - blended) <= ROUNDING) blended else drawn }

        // Then
        assertEquals(expected, actual)
    }

    // A portrait cover, each of its rows a shade of red darker to lighter down it, across a phone's card wider than it:
    // the row at the card's top is below the cover's top, so it is cut around a point, and above where a cut around its
    // middle would start, so more is kept of its top than of its foot.
    @Test
    fun `a portrait cover on a wide card is cut a little above its middle`() = onAPhone {
        // Given
        setContent { BookTheme { Shelf(anOldRoadBesideTheLighthouse(aPortraitCover()), WidthClass.Phone, {}, {}, {}, {}) } }
        val expected = true

        // When
        waitForIdle()
        val drawn = onNode(hasTestTag(COVER), useUnmergedTree = true).captureToImage()
        val shown = GRADIENT_SPAN * drawn.height / drawn.width
        val aboutTheMiddle = (STEPS - shown) / 2
        val top = drawn.toPixelMap()[drawn.width / 2, 0].channels()[RED]
        val actual = top in ROUNDING until aboutTheMiddle - ROUNDING

        // Then
        assertEquals(expected, actual)
    }

    // A landscape cover, each of its columns a shade of green darker to lighter across it, on a desktop's card taller
    // than it is wide: it is cut as much at its left as at its right.
    @Test
    fun `a landscape cover on a tall card is cut around its middle across`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(anOldRoadBesideTheLighthouse(aLandscapeCover()), WidthClass.Desktop, {}, {}, {}, {}) } }
        val expected = true

        // When
        waitForIdle()
        val drawn = onNode(hasTestTag(COVER), useUnmergedTree = true).captureToImage()
        val shown = GRADIENT_SPAN * drawn.width / drawn.height
        val aboutTheMiddle = (STEPS - shown) / 2
        // Halfway down the band of cover over the words, clear of the seal at its corner and the veil at its foot.
        val left = drawn.toPixelMap()[1, drawn.height / 4].channels()[GREEN]
        val actual = abs(left - aboutTheMiddle) <= ROUNDING

        // Then
        assertEquals(expected, actual)
    }

    /** A colour's red, green and blue, from 0 to 255. */
    private fun Color.channels(): List<Int> = listOf(red, green, blue).map { (it * FULL).roundToInt() }

    /** The old road, its cover read, and the lighthouse, with none, on the shelf. */
    private fun anOldRoadBesideTheLighthouse(cover: ImageBitmap = OLD_ROAD_PAINTING) = ShelfScreen.Listed(
        listOf(THE_OLD_ROAD, THE_LIGHTHOUSE).map(::cardOf),
        covers = mapOf(PluginId.of(THE_OLD_ROAD) to cover),
    )

    /** Where each part tagged [tag] is drawn. */
    private fun ComposeUiTest.drawn(tag: String): List<DpRect> {
        waitForIdle()
        return onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRootDp() }
    }

    /** Where the card of the tests' adventure [adventure] is, found by its title. */
    private fun ComposeUiTest.cardAt(adventure: String): DpRect =
        onAllNodes(hasText(titleOf(adventure)) and hasClickAction()).onFirst().getUnclippedBoundsInRoot()

    /** A rectangle's sides, left, top, right and bottom, to a tenth of a dp. */
    private fun tenths(rect: DpRect): List<Int> = listOf(rect.left, rect.top, rect.right, rect.bottom).map { (it.value * TENTHS).roundToInt() }

    private fun SemanticsNode.boundsInRootDp(): DpRect = with(layoutInfo.density) {
        DpRect(boundsInRoot.left.toDp(), boundsInRoot.top.toDp(), boundsInRoot.right.toDp(), boundsInRoot.bottom.toDp())
    }

    private companion object {
        /** Tenths of a dp in a dp. */
        const val TENTHS = 10

        /** Where a rectangle's left, right and bottom sides are among its sides. */
        const val LEFT = 0
        const val RIGHT = 2
        const val BOTTOM = 3

        /** A black cover's side, in pixels. */
        const val BLACK_SIDE = 8

        /** A pixel inside the veil's margin, clear of its words. */
        const val WITHIN_MARGIN = 4

        /** A channel's most, and how far a drawn one may stray from its blend by rounding. */
        const val FULL = 255f
        const val ROUNDING = 2

        /** A channel's shades, one to a row or column of a test cover, and the cover's other side. */
        const val STEPS = 256
        const val GRADIENT_SPAN = 64

        /** Where red and green are among a colour's channels. */
        const val RED = 0
        const val GREEN = 1

        /** A cover, drawn when a test runs, four times as tall as it is wide, each row a shade of red, darkest at its top. */
        fun aPortraitCover(): ImageBitmap = shaded(GRADIENT_SPAN, STEPS) { row -> Color(row, 0, 0) }

        /** A cover, drawn when a test runs, four times as wide as it is tall, each column a shade of green, darkest at its left. */
        fun aLandscapeCover(): ImageBitmap = shaded(STEPS, GRADIENT_SPAN, across = true) { column -> Color(0, column, 0) }

        /** A picture [wide] by [tall] drawn in bands, a row each down it, or a column each [across] it, each [shade]d by its place. */
        fun shaded(wide: Int, tall: Int, across: Boolean = false, shade: (Int) -> Color): ImageBitmap = ImageBitmap(wide, tall).also { picture ->
            val canvas = Canvas(picture)
            (0 until STEPS).forEach { step ->
                val band = if (across) Rect(step.toFloat(), 0f, step + 1f, tall.toFloat()) else Rect(0f, step.toFloat(), wide.toFloat(), step + 1f)
                canvas.drawRect(band, Paint().apply { color = shade(step) })
            }
        }
    }
}
