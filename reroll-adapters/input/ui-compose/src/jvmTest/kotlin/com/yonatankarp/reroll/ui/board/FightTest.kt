package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.ROAD_MAP
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.table.PAINTING
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road as recorded, the wizard Corin Vale's first turn, drawn on the game's page.
@OptIn(ExperimentalTestApi::class)
class FightTest {
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight()))

    private val theirTurn = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, THEIR_TURN)

    /** The one seat or token at the board's edge that tells [name] with a place in the turn order. */
    private fun toldInTurn(name: String) = hasContentDescription(name, substring = true) and hasContentDescription(" in turn", substring = true)

    /** The place in the turn order [name] is told. */
    private fun androidx.compose.ui.test.ComposeUiTest.placeOf(name: String): String =
        onNode(toldInTurn(name)).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
            .firstNotNullOf { Regex("(\\w+) in turn").find(it)?.groupValues?.get(1) }

    private fun androidx.compose.ui.test.ComposeUiTest.fitted(): Boolean =
        onNodeWithContentDescription(FIT).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Disabled) != null

    @Test
    fun `the wizard's seat says it is his turn, his hit points and his place last in the turn order`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf("Corin Vale, you, HP 8/8, 6th in turn")

        // When
        val actual = onNode(theirTurn).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each fighter, seated or at the board's edge, is told their place in the order they act`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val fighters = listOf("Bram", "Tobin", "Oren", "Goblin Warrior", "Goblin Chief", "Corin Vale")
        val expected = listOf("1st", "2nd", "3rd", "4th", "5th", "6th")

        // When
        val actual = fighters.map { placeOf(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the foes stand in a column at the board's right edge`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = true

        // When
        val board = onNodeWithTag(BOARD).getUnclippedBoundsInRoot()
        val actual = listOf("Goblin Warrior", "Goblin Chief").all { onNode(toldInTurn(it)).getUnclippedBoundsInRoot().left >= board.right }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the board stands in place of the painting while the fight goes on`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf(1, 0)

        // When
        val actual = listOf(onAllNodesWithTag(BOARD).fetchSemanticsNodes().size, onAllNodesWithTag(PAINTING).fetchSemanticsNodes().size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board on a desktop opens fitted whole`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = true

        // When
        val actual = fitted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board zoomed in can be fitted whole again`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = false

        // When
        onNodeWithContentDescription(ZOOM_IN).performClick()
        val actual = fitted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fitting a zoomed board fits it whole`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        onNodeWithContentDescription(ZOOM_IN).performClick()
        val expected = true

        // When
        onNodeWithContentDescription(FIT).performClick()
        val actual = fitted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board on a phone opens zoomed in with squares a fingertip across`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = false

        // When
        val actual = fitted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the wizard's seat reads as his, with his hit points and place`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = listOf("Corin Vale, you, HP 8/8, 6th in turn")

        // When
        val actual = onNode(theirTurn).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a battle map is drawn cropped to the part its squares cover`() = inADesktopWindow {
        // Given
        val aMapHalfWoodHalfWater = ImageBitmap(2, 1).also { picture ->
            Canvas(picture).apply {
                drawRect(0f, 0f, 1f, 1f, Paint().apply { color = WOOD })
                drawRect(1f, 0f, 2f, 1f, Paint().apply { color = WATER })
            }
        }
        val theWaterHalf = Combat.Board.BattleMap(ROAD_MAP, Combat.Board.BattleMap.Crop(1, 0, 1, 1))
        val aBoardOfOneSquare = Combat.Board(1, 1, theWaterHalf, emptySet(), emptyList(), emptySet())
        setContent { BookTheme { FightBoard(aBoardOfOneSquare, emptyList(), mapOf<PicturePath, ImageBitmap>(ROAD_MAP to aMapHalfWoodHalfWater), touched = false, ZoomKeys(), picked = null, onWalk = {}, onPick = {}, onPreview = {}) } }
        val expected = WATER

        // When
        val drawn = onNodeWithTag(BOARD).captureToImage().toPixelMap()
        val actual = drawn[drawn.width / 2, drawn.height / 2]

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val WOOD = Color(0xFF7A4A1E)
        val WATER = Color(0xFF1E5A7A)
    }
}
