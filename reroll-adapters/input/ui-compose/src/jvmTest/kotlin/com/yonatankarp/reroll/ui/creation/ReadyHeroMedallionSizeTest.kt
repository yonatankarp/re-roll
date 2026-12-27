package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.aCreationStep
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theWaysInWithAPortrait
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

// On a phone a ready hero's portrait is drawn at a medallion's full size, so it can be made out, on a tile still a fingertip tall.
@OptIn(ExperimentalTestApi::class)
class ReadyHeroMedallionSizeTest {
    private val theWaysIn = theWaysInWithAPortrait(WARRIOR_TOKEN)
    private val readyHeroes = theWaysIn.doors[0]
    private val pictured = readyHeroes.choices[0]

    // Made inside the window, once Compose's graphics are there.
    private fun red() = ImageBitmap(40, 40).also { Canvas(it).drawRect(0f, 0f, 40f, 40f, Paint().apply { color = Color.Red }) }

    @Test
    fun `on a phone the ready hero's portrait is a medallion's size, on a tile a fingertip tall`() = onAPhone {
        // Given
        setContent { aCreationStep(theWaysIn, Making.Through(readyHeroes), WidthClass.Phone, pictures = mapOf(WARRIOR_TOKEN to red())) }
        val expected = listOf(Sizes.medallion, Sizes.medallion, true)

        // When
        val portrait = onNodeWithTag(TILE_PORTRAIT, useUnmergedTree = true).getBoundsInRoot()
        val tile = onNode(hasClickAction() and hasText(pictured.label)).getBoundsInRoot()
        val actual = listOf(portrait.right - portrait.left, portrait.bottom - portrait.top, tile.bottom - tile.top >= 48.dp)

        // Then
        assertEquals(expected, actual)
    }
}
