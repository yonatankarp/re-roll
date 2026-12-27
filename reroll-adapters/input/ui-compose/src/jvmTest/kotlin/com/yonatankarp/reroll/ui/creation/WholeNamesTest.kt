package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.makingAHero
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The class tiles of making a hero, as the goblin ambush recorded them, on the game's own two-page spread: a name too
// long for its narrow tile steps down a size of type rather than break inside a word.
@OptIn(ExperimentalTestApi::class)
class WholeNamesTest {
    private val theClasses = RecordedView.of(CLASS).creation.groups.flatMap { it.choices }.map { it.label }

    @Test
    fun `no class name breaks inside a word on a desktop`() = inADesktopWindow {
        // Given
        atTheClasses()
        val expected = theClasses.associateWith { it.split(' ') }

        // When
        val actual = theClasses.associateWith { wordsAsLaidOut(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no class name breaks inside a word on a phone`() = onAPhone {
        // Given
        atTheClasses()
        val expected = theClasses.associateWith { it.split(' ') }

        // When
        val actual = theClasses.associateWith { wordsAsLaidOut(it) }

        // Then
        assertEquals(expected, actual)
    }

    /** At the class step, reached from the shelf through the game's own routes. */
    private fun ComposeUiTest.atTheClasses() {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = makingAHero(CLASS, creation = RecordedView.of(CLASS).creation)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(theClasses.first()).fetchSemanticsNodes().isNotEmpty() }
    }

    /** The words of [label]'s tile as its lines are laid out: each line's own words, so a word split in two reads as two. */
    private fun ComposeUiTest.wordsAsLaidOut(label: String): List<String> {
        val layouts = mutableListOf<TextLayoutResult>()
        val _ = onNodeWithText(label).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val layout = layouts.single()
        return (0 until layout.lineCount).flatMap { line ->
            label.substring(layout.getLineStart(line), layout.getLineEnd(line)).split(' ').filter { it.isNotEmpty() }
        }
    }

    private companion object {
        const val CLASS = "creation-class"
    }
}
