package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.board.middleOf
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Battle
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's turns in the fight on the road as the old game recorded them: whose turn it is heading the
// actions, what the turn has left, and how hard a foe picked is to hit.
@OptIn(ExperimentalTestApi::class)
class TurnHeadTest {
    @Test
    fun `the actions are headed by whose turn it is`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight()))) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(CORIN_VALES_TURN).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the sheet is headed by whose turn it is`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight())), WidthClass.Phone) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(CORIN_VALES_TURN).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once light is cast the action is read out as spent and the bonus action is not`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-lit")))) }
        val expected = listOf(1, 0, 1, 0)

        // When
        val actual = listOf(ACTION_SPENT, "Action", "Bonus action", BONUS_ACTION_SPENT).map { onAllNodesWithContentDescription(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once ten feet are walked the movement left is read out in the systems words`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-walked")))) }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription(TWENTY_FEET_LEFT).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once ten feet are walked pointing at the square beside the wizard stripes the movement the step would spend`() = inADesktopWindow {
        // Given
        val walked = aWalkInTheFight("combat-walked")
        setContent { aPlay(theOldRoadOn(Page.of(walked))) }
        val expected = 1

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(requireNotNull(walked.fight?.board), BESIDE_THE_WIZARD)) }
        waitForIdle()
        val actual = onAllNodesWithTag(SPENDING, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with nothing pointed at the movement left has no stripes`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-walked")))) }
        val expected = 0

        // When
        val actual = onAllNodesWithTag(SPENDING, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pointing at a square sleep is aimed at stripes none of the movement`() = inADesktopWindow {
        // Given
        val aiming = aWalkInTheFight("combat-aiming")
        setContent { aPlay(theOldRoadOn(Page.of(aiming))) }
        val expected = 0

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(requireNotNull(aiming.fight?.board), BESIDE_THE_WIZARD)) }
        waitForIdle()
        val actual = onAllNodesWithTag(SPENDING, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief picked tells its armour class with its cover`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight())).copy(picked = THE_CHIEF)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(THE_CHIEFS_ARMOUR).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `oren picked tells no armour class as the system gives none for an ally`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight())).copy(picked = OREN)) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(ARMOR_CLASS, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once light is cast the actions dot is drawn hollow and the bonus actions filled`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-lit")))) }
        val expected = true

        // When
        val middle = with(density) { Battle.turnMark.toPx() / 2 }.toInt()
        val (spent, left) = listOf(ACTION_SPENT, "Bonus action").map { said ->
            val drawn = onNodeWithContentDescription(said).captureToImage().toPixelMap()
            drawn[middle, drawn.height / 2].luminance()
        }
        val actual = spent > left

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val OREN = ActorId("companion-3")
        const val CORIN_VALES_TURN = "Corin Vale's turn"
        const val ACTION_SPENT = "Action, spent"
        const val BONUS_ACTION_SPENT = "Bonus action, spent"
        const val TWENTY_FEET_LEFT = "20 of 30 ft left"
        const val THE_CHIEFS_ARMOUR = "Armor Class 17, with half cover"
        const val ARMOR_CLASS = "Armor Class"
        val BESIDE_THE_WIZARD = Combat.Square(8, 4)
    }
}
