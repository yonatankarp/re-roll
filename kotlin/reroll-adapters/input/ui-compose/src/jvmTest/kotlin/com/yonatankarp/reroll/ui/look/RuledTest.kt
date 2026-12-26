package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Words on a ruled page sit on its rules: every baseline of every line, at each of the book's sizes of type, at the
// book's own text size and at the largest, on a screen of ordinary and of double density.
@OptIn(ExperimentalTestApi::class)
class RuledTest {
    @Test
    fun `every baseline sits on a rule, no line closer than its type is tall, at every size of type and every text size`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = SCREENS.flatMap { density -> TEXT_SIZES.flatMap { scale -> offRule(Density(density, scale)) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules lie where the baselines do, a line apart`() = inADesktopWindow {
        // Given
        var spacing = 0
        setContent {
            BookTheme {
                spacing = Ruled.rulePx()
                Spacer(Modifier.width(SMALL).height(TALL).background(Palette.panel).ruled())
            }
        }
        val expected = (0 until RULES).map { Ruled.ruleIn(it * spacing, spacing) - 1 }

        // When
        val image = onNodeWithTag(RULED_PAGE).captureToImage().toPixelMap()
        val actual = (0 until image.height).filter { image[image.width / 2, it] != image[image.width / 2, 0] }.take(RULES)

        // Then
        assertEquals(expected, actual)
    }

    /** Where, on a page ruled at [density], a line of each size of type has its baseline off the rules ("18.0sp line 2"), or its lines overlap. */
    private fun offRule(density: Density): List<String> {
        val off = mutableListOf<String>()
        inADesktopWindow {
            var spacing = 0
            setContent {
                BookTheme {
                    CompositionLocalProvider(LocalDensity provides density) {
                        spacing = Ruled.rulePx()
                        // Scrolled, so the page is as tall as what is written on it.
                        Column(Modifier.verticalScroll(rememberScrollState()).width(WIDE).ruled()) {
                            TypeScale.all.forEach { size ->
                                // A row's words beside a smaller mark sit on the rules too, from the row's top.
                                Row(Modifier.onRule().padding(top = SMALL)) {
                                    Text(SIZED, Modifier.onRule(), style = ruled(MaterialTheme.typography.labelMedium))
                                    Text(WORDS, Modifier.onRule(), style = ruled(MaterialTheme.typography.bodyLarge.copy(fontSize = size)))
                                }
                            }
                        }
                    }
                }
            }
            val page = onNodeWithTag(RULED_PAGE).fetchSemanticsNode().positionInRoot.y
            val lines = baselines()
            assertTrue(lines.size >= TypeScale.all.size * 3, "every size wraps over lines: ${lines.size}")
            lines.forEach { (size, line, baseline) ->
                val fromRule = (baseline - page - Ruled.ruleIn(0, spacing)).mod(spacing.toFloat())
                if (minOf(fromRule, spacing - fromRule) > HALF_PIXEL) off += "$size line ${line + 1} at ${density.density}x${density.fontScale}"
            }
            // Large type takes as many rules as it is tall, never fewer.
            lines.zipWithNext().filter { (above, below) -> above.first == below.first && below.second == above.second + 1 }.forEach { (above, below) ->
                if (below.third - above.third < with(density) { above.first.toPx() }) off += "${above.first} set tighter than it is tall"
            }
        }
        return off
    }

    /** Each line laid out on the page: the size of its type, its place in its text, and its baseline in the window. */
    private fun ComposeUiTest.baselines(): List<Triple<TextUnit, Int, Float>> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().flatMap { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            val _ = node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            val layout = layouts.single()
            (0 until layout.lineCount).map { Triple(layout.layoutInput.style.fontSize, it, node.positionInRoot.y + layout.getLineBaseline(it)) }
        }

    private companion object {
        /** A screen of ordinary density, and one of double. */
        val SCREENS = listOf(1f, 2f)

        /** The book's own text size, and the largest a player can set (175%). */
        val TEXT_SIZES = listOf(1f, 1.75f)

        const val WORDS = "The old road climbs east between the pines, and somewhere ahead a crow calls twice."
        const val SIZED = "1"
        val WIDE = 240.dp
        val SMALL = 8.dp
        val TALL = 200.dp
        const val RULES = 4
        const val HALF_PIXEL = 0.5f
    }
}
