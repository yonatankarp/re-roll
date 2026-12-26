package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.aCreationStep
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theClassStepAllPictured
import com.yonatankarp.reroll.ui.fixtures.theClassStepPictured
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.splitsAWord
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// A class's card with its picture read is drawn by it in a medallion, the other cards by their class's glyph; and the
// hero being made shows its picture, read, in its medallion, its initial where it has none.
@OptIn(ExperimentalTestApi::class)
class ClassArtTest {
    // Made inside the window, once Compose's graphics are there.
    private fun red() = ImageBitmap(40, 40).also { Canvas(it).drawRect(0f, 0f, 40f, 40f, Paint().apply { color = Color.Red }) }

    private fun ComposeUiTest.reds(tag: String? = null): Int =
        (tag?.let { onNodeWithTag(it, useUnmergedTree = true) } ?: onRoot()).captureToImage().toPixelMap().let { map ->
            (0 until map.width).sumOf { x -> (0 until map.height).count { y -> map[x, y] == Color.Red } }
        }

    @Test
    fun `a class card with its picture read is drawn by it, the others by their glyphs`() {
        // Given
        val step = theClassStepPictured(card = WARRIOR_TOKEN)
        val cards = step.groups[0].choices.size
        var actual = listOf<Any>()
        val expected = listOf<Any>(1, cards - 1, true)

        // When
        inADesktopWindow {
            val picture = red()
            setContent { aCreationStep(step, pictures = mapOf(WARRIOR_TOKEN to picture)) }
            actual = listOf(
                onAllNodesWithTag(TILE_PORTRAIT, useUnmergedTree = true).fetchSemanticsNodes().size,
                onAllNodesWithTag(TILE_PICTURE, useUnmergedTree = true).fetchSemanticsNodes().size,
                reds(TILE_PORTRAIT) > 0,
            )
        }

        // Then
        assertEquals(expected, actual)
    }

    private fun phoneReds(read: Boolean): Int {
        var found = 0
        onAPhone {
            val pictures = if (read) mapOf(WARRIOR_TOKEN to red()) else emptyMap()
            setContent { aCreationStep(theClassStepPictured(hero = WARRIOR_TOKEN), width = WidthClass.Phone, pictures = pictures) }
            found = reds()
        }
        return found
    }

    private fun heroReds(read: Boolean): Int {
        var found = 0
        inADesktopWindow {
            val hero = requireNotNull(theClassStepPictured().hero)
            val picture = if (read) red() else null
            setContent { BookTheme { Box(Modifier.testTag(HERO)) { HeroCard(hero, picture = picture) } } }
            found = reds(HERO)
        }
        return found
    }

    @Test
    fun `on a phone the hero folded above the step shows its picture, read, and nothing of it unread`() {
        // Given
        val expected = true to true

        // When
        val actual = (phoneReds(read = true) > 0) to (phoneReds(read = false) == 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's medallion shows its picture where it has one, and its initial otherwise`() {
        // Given
        val expected = true to true

        // When
        val actual = (heroReds(read = true) > 0) to (heroReds(read = false) == 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three across on the desktop's page, a class card drawn by its picture keeps its name whole`() {
        // Given
        val step = theClassStepAllPictured(WARRIOR_TOKEN)
        val names = step.groups[0].choices.map { it.label }
        var actual = listOf<String>()
        val expected = emptyList<String>()

        // When
        inADesktopWindow {
            val picture = red()
            val screen = theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = emptyList()).copy(creation = step))).copy(pieces = mapOf(WARRIOR_TOKEN to picture))
            setContent { aPlay(screen) }
            waitForIdle()
            actual = names.filter { name ->
                val layouts = mutableListOf<TextLayoutResult>()
                onAllNodesWithText(name, useUnmergedTree = true).onFirst().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                layouts.single().splitsAWord(name)
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val HERO = "hero"
    }
}
