package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_ROLLS
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.RULED_PAGE
import com.yonatankarp.reroll.ui.look.Ruled
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The journal's story, rolls and leads are written on ruled paper, every line's baseline on a rule, at the book's own
// text size and at the largest, on a desktop and on a phone.
@OptIn(ExperimentalTestApi::class)
class JournalRulesTest {
    private val journal = theOldRoadOn(Page.of(aWalkIntoTheFight().copy(rolls = THE_AMBUSH_ROLLS)), open = PlayScreen.Open.Journal)

    @Test
    fun `every line of the journal's story sits on a rule`() = assertOnRules(PlayScreen.JournalTab.Story)

    @Test
    fun `every line of the journal's rolls sits on a rule`() = assertOnRules(PlayScreen.JournalTab.Rolls)

    @Test
    fun `every line of the journal's leads sits on a rule`() = assertOnRules(PlayScreen.JournalTab.Leads)

    private fun assertOnRules(tab: PlayScreen.JournalTab) {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = WIDTHS.flatMap { width -> TEXT_SIZES.flatMap { scale -> offRule(tab, width, scale) } }

        // Then
        assertEquals(expected, actual)
    }

    /** The lines of [tab] whose baseline is off the rules, at [width] and the text scaled by [scale]. */
    private fun offRule(tab: PlayScreen.JournalTab, width: WidthClass, scale: Float): List<String> {
        val off = mutableListOf<String>()
        inADesktopWindow {
            var spacing = 0
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                    BookTheme { spacing = Ruled.rulePx() }
                    aPlay(journal.copy(tab = tab), width = width)
                }
            }
            val page = onNodeWithTag(RULED_PAGE, useUnmergedTree = true).fetchSemanticsNode()
            val lines = linesIn(page)
            assertTrue(lines.isNotEmpty(), "the $tab tab has lines")
            lines.forEach { (text, baseline) ->
                val fromRule = (baseline - page.positionInRoot.y - Ruled.ruleIn(0, spacing)).mod(spacing.toFloat())
                if (minOf(fromRule, spacing - fromRule) > HALF_PIXEL) off += "$width ${scale}x: ${text.take(SAID)}"
            }
        }
        return off
    }

    /** Each line of text written on [page]: its words and its baseline in the window. */
    private fun ComposeUiTest.linesIn(page: SemanticsNode): List<Pair<String, Float>> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { node -> generateSequence(node.parent) { it.parent }.any { it.id == page.id } }
            .flatMap { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                val _ = node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                val layout = layouts.single()
                (0 until layout.lineCount).map { layout.layoutInput.text.text to node.positionInRoot.y + layout.getLineBaseline(it) }
            }

    private companion object {
        val WIDTHS = listOf(WidthClass.Desktop, WidthClass.Phone)

        /** The book's own text size, and the largest a player can set (175%). */
        val TEXT_SIZES = listOf(1f, 1.75f)

        const val HALF_PIXEL = 0.5f
        const val SAID = 40
    }
}
