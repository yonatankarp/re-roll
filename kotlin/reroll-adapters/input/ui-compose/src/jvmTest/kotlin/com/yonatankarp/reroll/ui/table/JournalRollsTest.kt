package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.fixtures.LEADS
import com.yonatankarp.reroll.ui.fixtures.ROLLS
import com.yonatankarp.reroll.ui.fixtures.STORY
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_ROLLS
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.boundsOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Ruled
import com.yonatankarp.reroll.ui.sheet.NO_ROLLS
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

// The journal's rolls over the old road, as the old game recorded them in the goblin ambush from its start to the
// merchant: Corin Vale's Perception check at the third input, and the merchant's dagger bought at the last.
@OptIn(ExperimentalTestApi::class)
class JournalRollsTest {
    private fun theRolls(rolls: List<List<Roll>> = THE_AMBUSH_ROLLS) =
        theOldRoadOn(Page.of(aWalkIntoTheFight().copy(rolls = rolls)), open = PlayScreen.Open.Journal).copy(tab = PlayScreen.JournalTab.Rolls)

    @Test
    fun `the journal's tabs are the story, the rolls and the leads, in that order`() = inADesktopWindow {
        // Given
        val everyClueSeen = theRolls().copy(leadsSeen = 2)
        setContent { aPlay(everyClueSeen) }
        val expected = listOf(STORY, ROLLS, LEADS)

        // When
        val actual = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].single().text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rolls tab sends up the rolls to show`() = inADesktopWindow {
        // Given
        val shown = mutableListOf<PlayScreen.JournalTab>()
        setContent { aPlay(theRolls().copy(tab = PlayScreen.JournalTab.Story), onTab = { shown += it }) }
        val expected = listOf(PlayScreen.JournalTab.Rolls)

        // When
        onNodeWithText(ROLLS).performClick()
        val actual = shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll shows who rolled and what over the arithmetic, then how it came out`() = inADesktopWindow {
        // Given
        setContent { aPlay(theRolls()) }
        val expected = listOf("Corin Vale Perception check", "11 + 3 = 14 vs DC 12", "Success")

        // When
        val actual = onNodeWithText("Perception check", substring = true).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll's mark is read out as success, or an attack's as a hit or a miss, and damage has none`() = inADesktopWindow {
        // Given
        setContent { aPlay(theRolls()) }
        val expected = listOf(
            "Corin Vale · Perception check · 11 + 3 = 14 vs DC 12, success",
            "Oren · Heavy Crossbow → Goblin Chief · 5 + 5 = 10 vs AC 15, miss",
            "Goblin Warrior · Damage taken · 13 radiant",
        )

        // When
        val actual = listOf("Perception check", "5 + 5 = 10", "13 radiant").map {
            onNodeWithText(it, substring = true).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the newest answer's rolls come first, each answer's in the order rolled`() = inADesktopWindow {
        // Given
        setContent { aPlay(theRolls()) }
        val expected = listOf("Shortbow → Goblin Chief", "3 piercing", "Guiding Bolt → Goblin Warrior", "13 radiant", "Perception check")

        // When
        val actual = expected.sortedBy { boundsOf(it).top }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ruled line is left blank between two answers' rolls`() = inADesktopWindow {
        // Given: the answers of one roll each, the Perception check, then the throw of the dagger that missed, shown first.
        val perception = THE_AMBUSH_ROLLS.first { answer -> answer.any { it.label == "Perception check" } }
        val missed = THE_AMBUSH_ROLLS.first { answer -> answer.any { it.math == "8 + 8 = 16 vs AC 17" } }
        var line = 0
        setContent {
            BookTheme { line = Ruled.rulePx() }
            aPlay(theRolls(listOf(perception, missed)))
        }
        val expected = 2 * line

        // When
        val actual = (baselineOf("Perception check") - baselineOf("8 + 8 = 16")).roundToInt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the die that counted leads its row, before who rolled and how it came out`() = inADesktopWindow {
        // Given
        setContent { aPlay(theRolls(listOf(listOf(ASH_STRIKES.copy(round = null))))) }
        val expected = listOf("11", "Ash Scimitar → Goblin Warrior", "11 + 4 = 15 vs AC 15", "Hit")

        // When
        val actual = onNodeWithText("Scimitar →", substring = true).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each round of a fight is headed once, where it changes`() = inADesktopWindow {
        // Given
        val rolls = listOf(ASH_STRIKES.copy(round = 2), ASH_STRIKES.copy(label = "Shortbow → Goblin Chief", round = 2), ASH_STRIKES)
        setContent { aPlay(theRolls(listOf(rolls))) }
        val expected = listOf("Round 2", "Round 3")

        // When
        val actual = onAllNodes(isHeading() and hasText("Round", substring = true)).fetchSemanticsNodes()
            .sortedBy { it.boundsInRoot.top }.map { it.config[SemanticsProperties.Text].single().text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no rolls the tab says there are none yet`() = inADesktopWindow {
        // Given
        setContent { aPlay(theRolls(emptyList())) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(NO_ROLLS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with rolls the tab does not say there are none`() = inADesktopWindow {
        // Given
        setContent { aPlay(theRolls()) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(NO_ROLLS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll's outcome sits on the line of who rolled and what`() = inADesktopWindow {
        // Given
        setContent { aPlay(theRolls(listOf(listOf(ASH_STRIKES.copy(round = null))))) }
        val expected = baselineOf("Ash Scimitar")

        // When
        val actual = baselineOf("Hit")

        // Then
        assertEquals(expected, actual, absoluteTolerance = 1f)
    }

    /** The first baseline of the words [words] begin, in the window. */
    private fun ComposeUiTest.baselineOf(words: String): Float {
        val node = onNodeWithText(words, substring = true, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        val _ = node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return node.positionInRoot.y + layouts.single().getLineBaseline(0)
    }

    private companion object {
        /** Ash's scimitar striking a goblin warrior on an 11, in the third round. */
        val ASH_STRIKES = Roll("Ash", "Scimitar → Goblin Warrior", "11 + 4 = 15 vs AC 15", Roll.Outcome.Hit, Roll.Kept(20, 11), round = 3)
    }
}
