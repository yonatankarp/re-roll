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
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theFightOnABareGrid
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
    private fun theArcher(face: Likeness.Face?, health: Float? = null, square: Combat.Square? = null) =
        Combat.Fighter(ActorId("bridge:archer-1"), ARCHER, Combat.Side.Enemy, false, emptyList(), square, Likeness(WARRIOR_TOKEN, face), health = health)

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
    private fun ComposeUiTest.discOf(fighter: Combat.Fighter): Set<Color> {
        setContent { BookTheme(still = true) { Token(fighter, aGroupPicture(), ON_THE_BOARD, Modifier.testTag(TAG)) } }
        return discDrawn()
    }

    private fun ComposeUiTest.discDrawn(token: SemanticsNodeInteraction = onNodeWithTag(TAG)): Set<Color> {
        val drawn = token.captureToImage().toPixelMap()
        val middle = drawn.width / 2.0
        val radius = middle - with(density) { Battle.tokenRing.toPx() } - EDGE
        return (0 until drawn.width).flatMap { x -> (0 until drawn.height).filter { y -> hypot(x + 0.5 - middle, y + 0.5 - middle) < radius }.map { y -> drawn[x, y] } }.toSet()
    }

    @Test
    fun `a token shows its face and nothing round it`() = inADesktopWindow {
        // Given
        val expected = setOf(Color.Red)

        // When
        val actual = discOf(theArcher(THE_FACE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the turn column a fighter's token shows its face and nothing round it`() = inADesktopWindow {
        // Given
        setContent { BookTheme(still = true) { TurnColumn(listOf(theArcher(THE_FACE)), emptySet(), mapOf(WARRIOR_TOKEN to aGroupPicture()), compact = false) } }
        val expected = setOf(Color.Red)

        // When
        val actual = discDrawn(onNodeWithContentDescription(ARCHER, useUnmergedTree = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the board a fighter's token shows its face and nothing round it`() = inADesktopWindow {
        // Given
        val road = requireNotNull(theFightOnABareGrid().board)
        val archer = theArcher(THE_FACE, square = Combat.Square(5, 5))
        setContent {
            BookTheme(still = true) {
                FightBoard(road, listOf(archer), mapOf(WARRIOR_TOKEN to aGroupPicture()), touched = false, ZoomKeys(), picked = null, onWalk = {}, onPick = {}, onPreview = {})
            }
        }
        val expected = setOf(Color.Red)

        // When
        val actual = discDrawn(onNodeWithContentDescription(ARCHER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token whose picture gives no face shows the picture's middle`() = inADesktopWindow {
        // Given
        val expected = setOf(Color.Blue)

        // When
        val actual = discOf(theArcher(face = null))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter down still shows its face and nothing round it`() = inADesktopWindow {
        // Given: a fighter down whose whole picture is of the face's colour, and so greyed as the face is.
        var picture by mutableStateOf(aPictureAllOf(Color.Red))
        setContent { BookTheme(still = true) { Token(theArcher(THE_FACE, health = 0f), picture, ON_THE_BOARD, Modifier.testTag(TAG)) } }
        val expected = discDrawn()

        // When
        picture = aGroupPicture()
        val actual = discDrawn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter down has its face drained of its colour`() = inADesktopWindow {
        // Given: no hue in it but the page's behind it, seen through.
        val expected = true

        // When
        val actual = discOf(theArcher(THE_FACE, health = 0f)).all { abs(it.red - it.green) < GREYISH }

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
        val actual = discDrawn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token whose picture is read again shows the new one`() = inADesktopWindow {
        // Given
        var picture by mutableStateOf(aPictureAllOf(Color.Blue))
        setContent { BookTheme(still = true) { Token(theArcher(THE_FACE), picture, ON_THE_BOARD, Modifier.testTag(TAG)) } }
        waitForIdle()
        val expected = setOf(Color.Red)

        // When
        picture = aGroupPicture()
        val actual = discDrawn()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val ARCHER = "Archer"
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
