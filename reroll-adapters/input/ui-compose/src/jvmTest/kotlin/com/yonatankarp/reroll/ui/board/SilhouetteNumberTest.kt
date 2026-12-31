package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals

// The number on the token of someone drawn as a silhouette, so two of a kind stay apart: an ink badge touching the token
// from outside, which hides none of its rings however small the token is. What a number adds is what is drawn otherwise
// than for the same fighter with none.
@OptIn(ExperimentalTestApi::class)
class SilhouetteNumberTest {
    private fun aMiller(number: String = "", health: Float = HURT, silhouette: Boolean = true, chosen: Int = 0) =
        Combat.Fighter(ActorId("bridge:ogre-1"), "$MILLER$number", Combat.Side.Enemy, false, emptyList(), null, null, chosen = chosen, health = health, silhouette = silhouette)

    /** [fighters] drawn one after another in one place by [token], with room round each for what stands out of it. */
    private fun ComposeUiTest.drawn(vararg fighters: Combat.Fighter, token: @Composable (Combat.Fighter) -> Unit): List<PixelMap> {
        var shown by mutableStateOf(fighters.first())
        setContent { BookTheme(still = true) { Box(Modifier.testTag(PLACE).padding(ROOM)) { token(shown) } } }
        return fighters.map {
            shown = it
            onNodeWithTag(PLACE).captureToImage().toPixelMap()
        }
    }

    /** Where this and [other] are drawn in different colours. */
    private fun PixelMap.differingFrom(other: PixelMap): List<Pair<Int, Int>> =
        (0 until width).flatMap { x -> (0 until height).filter { y -> this[x, y] != other[x, y] }.map { y -> x to y } }

    /** The pixels a number adds to a token [size] across, and those of them inside the token's outermost ring. */
    private fun ComposeUiTest.addedBy(number: String, size: Dp): Pair<List<Pair<Int, Int>>, List<Pair<Int, Int>>> {
        val (plain, numbered) = drawn(aMiller(), aMiller(number)) { Token(it, null, size) }
        val added = plain.differingFrom(numbered)
        val middle = plain.width / 2.0
        val radius = with(density) { size.toPx() } / 2 - TOUCHING
        return added to added.filter { (x, y) -> hypot(x + 0.5 - middle, y + 0.5 - middle) < radius }
    }

    /** Whether the badge a [number] adds to a token [size] across is as wide and as high as a badge, and how much of the token it hides. */
    private fun ComposeUiTest.badgeOf(number: String, size: Dp): List<Any> {
        val (added, hiding) = addedBy(number, size)
        val sides = listOf(added.maxOf { it.first } - added.minOf { it.first }, added.maxOf { it.second } - added.minOf { it.second })
        return sides.map { it in A_BADGE_OR_SO } + hiding.size
    }

    @Test
    fun `the least token's number of two figures is on a whole badge that hides none of its rings`() = inADesktopWindow {
        // Given
        val expected = listOf(true, true, 0)

        // When
        val actual = badgeOf(" 12", LEAST)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a small token's number of one figure is on a whole badge that hides none of its rings`() = inADesktopWindow {
        // Given
        val expected = listOf(true, true, 0)

        // When
        val actual = badgeOf(" 4", SMALL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a large token's number is on a whole badge that hides none of its rings`() = inADesktopWindow {
        // Given
        val expected = listOf(true, true, 0)

        // When
        val actual = badgeOf(" 4", LARGE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a silhouette's number is told in parchment on ink`() = inADesktopWindow {
        // Given
        val expected = listOf(true, true)

        // When
        val (plain, numbered) = drawn(aMiller(), aMiller(" 4")) { Token(it, null, LARGE) }
        val added = plain.differingFrom(numbered).map { (x, y) -> numbered[x, y] }
        val actual = listOf(Scheme.Light.ink in added, Scheme.Light.parchment in added)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the number of a silhouette down is faint with it`() = inADesktopWindow {
        // Given: a badge still, but none of it in full ink.
        val expected = listOf(true, false)

        // When
        val (plain, numbered) = drawn(aMiller(health = 0f), aMiller(" 4", health = 0f)) { Token(it, null, LARGE) }
        val added = plain.differingFrom(numbered).map { (x, y) -> numbered[x, y] }
        val actual = listOf(added.isNotEmpty(), Scheme.Light.ink in added)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two silhouettes of a kind are told apart in the turn column by their numbers`() = inADesktopWindow {
        // Given
        val expected = true

        // When
        val (first, second) = drawn(aMiller(" 1"), aMiller(" 2")) { TurnColumn(listOf(it), emptySet(), emptyMap(), compact = false) }
        val actual = first.differingFrom(second).isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with initials shows no number`() = inADesktopWindow {
        // Given
        val expected = 0

        // When
        val (plain, fourth) = drawn(aMiller(silhouette = false), aMiller(" 4", silhouette = false)) { Token(it, null, LARGE) }
        val actual = plain.differingFrom(fourth).size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `how many times a small token is chosen is told clear of its number and of the next one's`() = inADesktopWindow {
        // Given: two of a kind on squares side by side, each number in the middle of its badge.
        val square = SMALL / Battle.TOKEN_SHARE
        setContent {
            BookTheme(still = true) {
                Row(Modifier.padding(ROOM), Arrangement.spacedBy(square - SMALL)) {
                    Token(aMiller(" 12", chosen = 2), null, SMALL)
                    Token(aMiller(" 13"), null, SMALL)
                }
            }
        }
        val expected = listOf(true, true)

        // When
        val count = onNodeWithText("\u00d72", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val (its, next) = listOf("12", "13").map { figures -> onNodeWithText(figures, useUnmergedTree = true).getUnclippedBoundsInRoot().let { (it.left + it.right) / 2 } }
        val actual = listOf(its + Battle.badge / 2 <= count.left + A_LINE, count.right - A_LINE <= next - Battle.badge / 2)

        // Then
        assertEquals(expected, actual)
    }

    /** Where the middle of the badge of a miller's number is on a board with small tokens, from the middle of its square, the miller on [square]. */
    private fun ComposeUiTest.badgeOnTheBoard(square: Combat.Square): DpOffset {
        val miller = Combat.Fighter(ActorId("bridge:ogre-1"), "$MILLER 12", Combat.Side.Enemy, false, emptyList(), square, null, health = HURT, silhouette = true)
        setContent {
            BookTheme(still = true) {
                FightBoard(
                    A_YARD, listOf(miller), emptyMap(), touched = false, ZoomKeys(), picked = null, onWalk = {}, onPick = {}, onPreview = {},
                    Modifier.size(A_SQUARE * A_YARD.columns, A_SQUARE * A_YARD.rows),
                )
            }
        }
        val figures = onNodeWithText("12", useUnmergedTree = true).getUnclippedBoundsInRoot()
        return DpOffset((figures.left + figures.right) / 2 - A_SQUARE * (square.x + 0.5f), (figures.top + figures.bottom) / 2 - A_SQUARE * (square.y + 0.5f))
    }

    @Test
    fun `in the board's lower left corner a number is moved in until its whole badge is on the board`() = inADesktopWindow {
        // Given: half a square less half a badge, left and down, puts the badge in the corner.
        val expected = listOf(true, true)

        // When
        val badge = badgeOnTheBoard(Combat.Square(0, A_YARD.rows - 1))
        val actual = listOf(badge.x + IN_THE_CORNER, badge.y - IN_THE_CORNER).map { it in -A_LINE..A_LINE }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `away from the board's edges a number is left below its fighter's token, clear of it`() = inADesktopWindow {
        // Given: as far across as down, a token's and a badge's radius away.
        val expected = listOf(true, true)

        // When
        val badge = badgeOnTheBoard(Combat.Square(3, 2))
        val actual = listOf(badge.x + CLEAR_OF_IT, badge.y - CLEAR_OF_IT).map { it in -A_LINE..A_LINE }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number's two figures fit across its badge`() = inADesktopWindow {
        // Given
        setContent { BookTheme(still = true) { Box(Modifier.padding(ROOM)) { Token(aMiller(" 88"), null, SMALL) } } }
        val expected = true

        // When
        val figures = onNodeWithText("88", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val actual = figures.right - figures.left <= INSIDE_ITS_EDGE

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name's number is its last word, where that is one`() {
        // Given
        val expected = mapOf("Goblin 4" to "4", "Old Mill Keeper 12" to "12", "Goblin 4th" to null, "Mill Keeper" to null, "Unit 7 Guard" to null, "7" to null, "" to null)

        // When
        val actual = expected.keys.associateWith(::numberOf)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val MILLER = "Mill Keeper"
        const val PLACE = "place"
        const val HURT = 0.75f

        /** Room for a badge standing out of a token. */
        val ROOM = 24.dp

        /** A token on a board zoomed out over a large map, on one of a usual size, and zoomed in. */
        val LEAST = 20.dp
        val SMALL = 26.dp
        val LARGE = 72.dp

        /** A yard of six squares by five, its squares as large as tokens of a usual size stand on. */
        val A_YARD = Combat.Board(6, 5, null, emptySet(), emptyList(), emptySet())
        val A_SQUARE = 31.dp

        /** From the middle of a corner square of 31 to the middle of a badge of 16 in its corner. */
        val IN_THE_CORNER = 7.5.dp

        /** Across, and down, from the middle of a token of 26 to that of a badge of 16 touching it: 21 on the diagonal. */
        val CLEAR_OF_IT = 14.8.dp

        /** A badge of 16 less its edge of 1 on either side. */
        val INSIDE_ITS_EDGE = 14.dp

        /** A badge's edge, which may run over the space beside a figure. */
        val A_LINE = 1.dp

        /** How far apart a badge's first and last pixels are, its edge antialiased or not. */
        val A_BADGE_OR_SO = 14..17

        /** Where a badge touches a token their edges share a pixel. */
        const val TOUCHING = 1
    }
}
