package com.yonatankarp.reroll.ui.board

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals

// A token shows the square of its picture its face is in, filling the disc, at the board's size and the turn column's,
// standing and down; and the middle of a picture that gives no face. The picture painted is green, its face's square red
// and the square in its middle blue, so whatever shows of another part shows in another colour.
@OptIn(ExperimentalTestApi::class)
class TokenFaceTest {
    private fun theArcher(face: Likeness.Face?, health: Float? = null) =
        Combat.Fighter(ActorId("bridge:archer-1"), "Archer", Combat.Side.Enemy, false, emptyList(), null, Likeness(WARRIOR_TOKEN, face), health = health)

    /** 400 by 800: the face's square, 100 a side, round (300, 100), and the 400 a side in the middle. */
    private fun aGroupPicture() = ImageBitmap(400, 800).also { picture ->
        val canvas = Canvas(picture)
        fun paint(part: Rect, colour: Color) = canvas.drawRect(part, Paint().apply { color = colour })
        paint(Rect(0f, 0f, 400f, 800f), Color.Green)
        paint(Rect(0f, 200f, 400f, 600f), Color.Blue)
        paint(Rect(250f, 50f, 350f, 150f), Color.Red)
    }

    private fun aPictureAllOf(colour: Color) = ImageBitmap(400, 800).also { Canvas(it).drawRect(Rect(0f, 0f, 400f, 800f), Paint().apply { color = colour }) }

    /** The colours the disc inside the token's rings draws, a line of them clear of its edge left out. */
    private fun ComposeUiTest.discOf(fighter: Combat.Fighter, size: Dp, rings: Dp): Set<Color> {
        setContent { BookTheme(still = true) { Token(fighter, aGroupPicture(), size, Modifier.testTag(TAG)) } }
        return discDrawn(size, rings)
    }

    private fun ComposeUiTest.discDrawn(size: Dp, rings: Dp): Set<Color> {
        val drawn = onNodeWithTag(TAG).captureToImage().toPixelMap()
        val middle = drawn.width / 2.0
        val radius = middle * (1 - rings / (size / 2)) - EDGE
        return (0 until drawn.width).flatMap { x -> (0 until drawn.height).filter { y -> hypot(x + 0.5 - middle, y + 0.5 - middle) < radius }.map { y -> drawn[x, y] } }.toSet()
    }

    @Test
    fun `on the board a token shows its face and nothing round it`() = inADesktopWindow {
        // Given
        val expected = setOf(Color.Red)

        // When
        val actual = discOf(theArcher(THE_FACE), ON_THE_BOARD, Battle.tokenRing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the turn column a token shows its face and nothing round it`() = inADesktopWindow {
        // Given
        val expected = setOf(Color.Red)

        // When
        val actual = discOf(theArcher(THE_FACE), Battle.orderToken, Battle.tokenRing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token whose picture gives no face shows the picture's middle`() = inADesktopWindow {
        // Given
        val expected = setOf(Color.Blue)

        // When
        val actual = discOf(theArcher(face = null), ON_THE_BOARD, Battle.tokenRing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter down still shows its face and nothing round it`() = inADesktopWindow {
        // Given: a fighter down whose whole picture is of the face's colour, and so greyed as the face is.
        var picture by mutableStateOf(aPictureAllOf(Color.Red))
        setContent { BookTheme(still = true) { Token(theArcher(THE_FACE, health = 0f), picture, ON_THE_BOARD, Modifier.testTag(TAG)) } }
        val expected = discDrawn(ON_THE_BOARD, Battle.tokenRing)

        // When
        picture = aGroupPicture()
        val actual = discDrawn(ON_THE_BOARD, Battle.tokenRing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter down has its face drained of its colour`() = inADesktopWindow {
        // Given: no hue in it but the page's behind it, seen through.
        val expected = true

        // When
        val actual = discOf(theArcher(THE_FACE, health = 0f), ON_THE_BOARD, Battle.tokenRing).all { abs(it.red - it.green) < GREYISH }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token given to another of the same picture shows the other's face`() = inADesktopWindow {
        // Given
        val picture = aGroupPicture()
        var shown by mutableStateOf(theArcher(THE_FACE))
        setContent { BookTheme(still = true) { Token(shown, picture, ON_THE_BOARD, Modifier.testTag(TAG)) } }
        waitForIdle()
        val expected = setOf(Color.Blue)

        // When
        shown = theArcher(ANOTHER_FACE)
        val actual = discDrawn(ON_THE_BOARD, Battle.tokenRing)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val TAG = "token"
        val ON_THE_BOARD = 96.dp

        /** The middle of the painted face's square and its side, as shares of a picture 400 by 800. */
        val THE_FACE = Likeness.Face.of(x = 0.75, y = 0.125, size = 0.25)

        /** One in the blue of the same picture. */
        val ANOTHER_FACE = Likeness.Face.of(x = 0.5, y = 0.5, size = 0.25)

        /** How far in from the disc's edge its colours are read, in pixels, clear of antialiasing. */
        const val EDGE = 2

        /** How near a drained colour's channels are to each other. */
        const val GREYISH = 0.05f
    }
}
