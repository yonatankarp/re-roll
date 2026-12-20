package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.yonatankarp.reroll.application.port.input.shown.Combat
import kotlin.test.Test
import kotlin.test.assertEquals

// The road's board, 16 squares by 11, framed in pixels: on a desktop's page, where a fitted square is 50 pixels and no
// least is asked, and on a phone, where a fitted square would be 25 pixels and a finger needs 48.
class FramingTest {
    private val onAPage = Framing(Size(800f, 600f), 16, 11, least = 0f)
    private val onAPhone = Framing(Size(400f, 300f), 16, 11, least = 48f)
    private val theWizardsSquare = Combat.Square(5, 4)

    @Test
    fun `a board looked at alone on a phone given back half its height keeps its squares and its middle as far as the board goes`() {
        // Given
        val alone = Framing(Size(400f, 600f), 16, 11, least = 48f)
        val looked = Framing.View(48f, Offset(-64f, -100f))
        val expected = Framing.View(48f, Offset(-64f, -228f))

        // When
        val actual = onAPhone.carried(looked, alone)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board zoomed past what a smaller frame allows is carried at the most it allows`() {
        // Given
        val wide = Framing(Size(1600f, 1100f), 16, 11, least = 0f)
        val looked = Framing.View(400f, Offset(-2000f, -1000f))
        val expected = 200f

        // When
        val actual = onAPage.carried(looked, wide).side

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board with room on a page opens fitted whole in the middle of its height`() {
        // Given
        val expected = Framing.View(50f, Offset(0f, 25f))

        // When
        val actual = onAPage.opening(theWizardsSquare)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board on a phone opens with squares a fingertip across around the one whose turn it is`() {
        // Given
        val expected = Framing.View(48f, Offset(-64f, -66f))

        // When
        val actual = onAPhone.opening(theWizardsSquare)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board on a phone opening on its corner square keeps the frame covered`() {
        // Given
        val expected = Framing.View(48f, Offset.Zero)

        // When
        val actual = onAPhone.opening(Combat.Square(0, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board on a phone with no one acting opens on its middle`() {
        // Given
        val expected = Framing.View(48f, Offset(-184f, -114f))

        // When
        val actual = onAPhone.opening(null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board on a phone centred on the wizard brings his square to the middle of the frame`() {
        // Given
        val expected = Framing.View(48f, Offset(-64f, -66f))

        // When
        val actual = onAPhone.centred(Framing.View(48f, Offset.Zero), theWizardsSquare)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board on a phone centred on its far corner square keeps the frame covered`() {
        // Given
        val expected = Framing.View(48f, Offset(-368f, -228f))

        // When
        val actual = onAPhone.centred(Framing.View(48f, Offset.Zero), Combat.Square(15, 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `zooming keeps the point zoomed about where it was`() {
        // Given
        val expected = Framing.View(100f, Offset(-400f, -250f))

        // When
        val actual = onAPage.zoomed(onAPage.fit(), 2f, Offset(400f, 300f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `zooming in stops at four times fitted`() {
        // Given
        val expected = 200f

        // When
        val actual = onAPage.zoomed(onAPage.fit(), 10f, Offset(400f, 300f)).side

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board too big to reach a fingertip at four times fitted zooms to a fingertip and no further`() {
        // Given
        val narrow = Framing(Size(160f, 300f), 16, 11, least = 48f)
        val expected = 48f

        // When
        val actual = narrow.zoomed(narrow.fit(), 10f, Offset(80f, 150f)).side

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `zooming out stops at fitted`() {
        // Given
        val expected = onAPage.fit()

        // When
        val actual = onAPage.zoomed(onAPage.fit(), 0.5f, Offset(400f, 300f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a notch in grows the board a quarter about the middle of the frame`() {
        // Given
        val expected = Framing.View(62.5f, Offset(-100f, -43.75f))

        // When
        val actual = onAPage.zoomedIn(onAPage.fit())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a notch out shrinks the board back about the middle of the frame`() {
        // Given
        val expected = onAPage.fit()

        // When
        val actual = onAPage.zoomedOut(onAPage.zoomedIn(onAPage.fit()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a notch out after a notch in comes back to fitted where the fitted square is no round number`() {
        // Given
        val onAShortPage = Framing(Size(800f, 300f), 16, 11, least = 0f)
        val expected = onAShortPage.fit()

        // When
        val actual = onAShortPage.zoomedOut(onAShortPage.zoomedIn(onAShortPage.fit()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a drag past the boards edge stops at its edge`() {
        // Given
        val expected = Framing.View(100f, Offset(0f, -250f))

        // When
        val actual = onAPage.panned(Framing.View(100f, Offset(-400f, -250f)), Offset(1000f, 0f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a drag past the boards far edge stops at its far edge`() {
        // Given
        val expected = Framing.View(100f, Offset(-400f, -500f))

        // When
        val actual = onAPage.panned(Framing.View(100f, Offset(-400f, -250f)), Offset(0f, -1000f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fitted board cannot zoom out`() {
        // Given
        val expected = false

        // When
        val actual = onAPage.zoomsOut(onAPage.fit())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board zoomed in a notch can zoom out`() {
        // Given
        val expected = true

        // When
        val actual = onAPage.zoomsOut(onAPage.zoomedIn(onAPage.fit()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board zoomed all the way in cannot zoom in`() {
        // Given
        val expected = false

        // When
        val actual = onAPage.zoomsIn(onAPage.zoomed(onAPage.fit(), 10f, Offset(400f, 300f)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fitted board can zoom in`() {
        // Given
        val expected = true

        // When
        val actual = onAPage.zoomsIn(onAPage.fit())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point on a fitted board lies on the square drawn under it`() {
        // Given
        val expected = theWizardsSquare

        // When
        val actual = onAPage.squareAt(onAPage.fit(), Offset(275f, 225f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point in the margin above a board shorter than its frame lies on no square`() {
        // Given
        val expected = null

        // When
        val actual = onAPage.squareAt(onAPage.fit(), Offset(275f, 10f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point past the last column lies on no square`() {
        // Given
        val expected = null

        // When
        val actual = onAPage.squareAt(onAPage.fit(), Offset(800f, 225f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point on a zoomed board moved about lies on the square drawn under it there`() {
        // Given
        val expected = Combat.Square(4, 3)

        // When
        val actual = onAPhone.squareAt(onAPhone.opening(theWizardsSquare), Offset(150f, 100f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square past the frames bottom right is brought in the least to lie whole at its edge`() {
        // Given
        val expected = Framing.View(48f, Offset(-128f, -84f))

        // When
        val actual = onAPhone.kept(Framing.View(48f, Offset.Zero), Combat.Square(10, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square past the frames left is brought in the least to lie whole at its edge`() {
        // Given
        val expected = Framing.View(48f, Offset(-48f, 0f))

        // When
        val actual = onAPhone.kept(Framing.View(48f, Offset(-200f, 0f)), Combat.Square(1, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square already whole in the frame leaves the board where it is`() {
        // Given
        val expected = Framing.View(48f, Offset(-100f, -50f))

        // When
        val actual = onAPhone.kept(expected, Combat.Square(5, 4))

        // Then
        assertEquals(expected, actual)
    }
}
