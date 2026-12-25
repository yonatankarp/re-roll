package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.up
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.board.ZOOM_IN
import com.yonatankarp.reroll.ui.fixtures.MAP
import com.yonatankarp.reroll.ui.fixtures.STORY
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Battle
import kotlin.test.Test
import kotlin.test.assertEquals

// The phone's Map in the fight on the road as the old game recorded it, decided by the owner: the board shown alone,
// with no sheet, so the player can look about the map, and a tap there bringing the page back.
@OptIn(ExperimentalTestApi::class)
class MapTabTest {
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight()))
    private val theBoardAlone = theFight.copy(mapped = true)

    @Test
    fun `in a fight the phones bar offers the map`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription(MAP).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the road with no fight the phones bar offers no map`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkOnTheOldRoad())), WidthClass.Phone) }
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription(MAP).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing the map asks for the board alone`() = onAPhone {
        // Given
        var asked = 0
        setContent { aPlay(theFight, WidthClass.Phone, onMap = { asked++ }) }
        val expected = 1

        // When
        onNodeWithContentDescription(MAP).performClick()
        waitForIdle()
        val actual = asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the board alone has no sheet of actions`() = onAPhone {
        // Given
        setContent { aPlay(theBoardAlone, WidthClass.Phone) }
        val expected = 1 to 0

        // When
        val actual = onAllNodesWithTag(BOARD).fetchSemanticsNodes().size to onAllNodesWithContentDescription(RAISE_ACTIONS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the board alone the map is the tab selected and the story is not`() = onAPhone {
        // Given
        setContent { aPlay(theBoardAlone, WidthClass.Phone) }
        val expected = listOf(true, false)

        // When
        val actual = listOf(MAP, STORY).map { onNodeWithContentDescription(it).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square tapped once on the board alone brings the page back`() = onAPhone {
        // Given
        var closed = 0
        setContent { aPlay(theBoardAlone, WidthClass.Phone, onClose = { closed++ }) }
        val expected = 1

        // When
        onNodeWithTag(BOARD).performTouchInput {
            val side = Battle.leastSquare.toPx()
            click(center + Offset(2 * side, -2 * side))
        }
        waitForIdle()
        val actual = closed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc on the board alone brings the page back`() = onAPhone {
        // Given
        var closed = 0
        setContent { aPlay(theBoardAlone, WidthClass.Phone, onClose = { closed++ }) }
        val expected = 1

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        val actual = closed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the board alone the 1 key takes no action unseen`() = onAPhone {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theBoardAlone, WidthClass.Phone, onChoose = { chosen += it.option }) }
        val expected = emptyList<Option.Id>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back on the page from the board alone the 1 key takes the first action at once though the handle held the keyboard`() = onAPhone {
        // Given
        var screen by mutableStateOf(theFight)
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(screen, WidthClass.Phone, onChoose = { chosen += it.option }) }
        onNodeWithContentDescription(RAISE_ACTIONS).requestFocus()
        screen = theBoardAlone
        waitForIdle()
        val expected = listOf(theFight.numbered.first().option)

        // When
        screen = theFight
        waitForIdle()
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros token dragged across squares on the board alone walks there and keeps the board alone`() = onAPhone {
        // Given
        var closed = 0
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theBoardAlone, WidthClass.Phone, onClose = { closed++ }, onWalk = { walked += it }) }
        val expected = 0 to 1

        // When
        val hero = onNode(hasContentDescription(THE_HERO) and hasClickAction()).fetchSemanticsNode().boundsInRoot.center
        onAllNodes(isRoot()).onFirst().performTouchInput {
            val side = Battle.leastSquare.toPx()
            down(hero)
            (1..DRAG_STEPS).forEach { moveTo(hero + Offset(2 * side * it / DRAG_STEPS, 0f)) }
            up()
        }
        waitForIdle()
        val actual = closed to walked.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the board shown alone on a phone and the window widened to a tablet the 1 key takes the first action`() = onAPhone {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theBoardAlone, WidthClass.Tablet, onChoose = { chosen += it.option }) }
        val expected = listOf(theFight.numbered.first().option)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the board zoomed in on the board alone keeps its squares as large as the sheet comes back`() = onAPhone {
        // Given
        var screen by mutableStateOf(theBoardAlone)
        setContent { aPlay(screen, WidthClass.Phone) }
        onNodeWithContentDescription(ZOOM_IN).performClick()
        waitForIdle()
        val expected = heroWidth()

        // When
        screen = theFight
        waitForIdle()
        val actual = heroWidth()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square tapped low on the board alone is still in view once the sheet comes back`() = onAPhone {
        // Given
        var screen by mutableStateOf(theBoardAlone)
        setContent { aPlay(screen, WidthClass.Phone, onClose = { screen = theFight }) }
        val hero = onNode(hasContentDescription(THE_HERO) and hasClickAction()).fetchSemanticsNode().boundsInRoot.center
        val expected = true

        // When
        onAllNodes(isRoot()).onFirst().performTouchInput { click(hero + Offset(0f, LOW * Battle.leastSquare.toPx())) }
        waitForIdle()
        val board = onNodeWithTag(BOARD).fetchSemanticsNode().boundsInRoot
        val slip = onNodeWithContentDescription(FIVE_DOWN_SAID).fetchSemanticsNode().boundsInRoot
        val actual = board.contains(slip.center)

        // Then
        assertEquals(expected, actual)
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteractionsProvider.heroWidth() =
        onNode(hasContentDescription(THE_HERO) and hasClickAction()).fetchSemanticsNode().boundsInRoot.width
}

private const val DRAG_STEPS = 10
private const val THE_HERO = "Corin Vale"

// Five squares below the hero, a walk of thirty feet on the first turn.
private const val LOW = 5
private const val FIVE_DOWN_SAID = "30 ft"
