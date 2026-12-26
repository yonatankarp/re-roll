package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.CHOICE_ROW
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// How a token on the board tells how its fighter stands, read out: the goblin warrior down in the fight on the road as
// first recorded, and prone and incapacitated once it has fallen asleep.
@OptIn(ExperimentalTestApi::class)
class TokenHealthTest {
    private fun androidx.compose.ui.test.ComposeUiTest.theWarriorsTokenSays(): String =
        // A token on the board, not its place in the turn order, says whether it is picked.
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and hasContentDescription(WARRIOR, substring = true)).fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].single()

    @Test
    fun `a goblin with no hit points left is read out as down`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight()))) }
        val expected = "$WARRIOR, $DOWN"

        // When
        val actual = theWarriorsTokenSays()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin fallen asleep is read out with each condition it is under`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-gained")))) }
        val expected = "$WARRIOR, Prone, Incapacitated"

        // When
        val actual = theWarriorsTokenSays()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn order reads out the conditions of a goblin fallen asleep`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-gained")))) }
        val expected = "$WARRIOR, Prone, Incapacitated"

        // When
        // Its place in the turn order, not its token on the board, which says whether it is picked.
        // A fight row aimed at it, read out with its full label, is not its place either.
        val actual = onNode(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected) and hasContentDescription(WARRIOR, substring = true) and !hasTestTag(CHOICE_ROW))
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].first()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val WARRIOR = "Goblin Warrior"
    }
}
