package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale picking Magic Missile's darts one at a time, and aiming Sleep, as the old game recorded them:
// the bar heading the actions with how far the pick has got, Cast once it can be, and Back, which Esc takes too.
@OptIn(ExperimentalTestApi::class)
class PlayPickingTest {
    private val oneDartAimed = theOldRoadOn(Page.of(aWalkInTheFight("combat-picking")))
    private val everyDartAimed = theOldRoadOn(Page.of(aWalkInTheFight("combat-picked")))
    private val aimingSleep = theOldRoadOn(Page.of(aWalkInTheFight("combat-aiming")))

    @Test
    fun `with one dart of three aimed the bar says one of three chosen`() = inADesktopWindow {
        // Given
        setContent { aPlay(oneDartAimed) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(ONE_OF_THREE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every dart aimed cast on the bar casts it`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(everyDartAimed, onChoose = { chosen += it.option }) }
        val expected = listOf(CAST)

        // When
        onAllNodesWithText(CAST_THREE_DARTS).onFirst().performClick()
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one dart of three aimed the bar offers no cast but the choices`() = inADesktopWindow {
        // Given
        setContent { aPlay(oneDartAimed) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(CAST_THREE_DARTS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every dart aimed the bar holds cast as its next step beside the numbered choice`() = inADesktopWindow {
        // Given
        setContent { aPlay(everyDartAimed) }
        val expected = 2

        // When
        val actual = onAllNodesWithText(CAST_THREE_DARTS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one dart of three aimed the bar shows no next step but going back stays a numbered choice alone`() = inADesktopWindow {
        // Given
        setContent { aPlay(oneDartAimed) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(CHOOSE_SOMETHING_ELSE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bars words on how far the pick has got are read out as they change`() = inADesktopWindow {
        // Given
        setContent { aPlay(oneDartAimed) }
        val expected = 1

        // When
        val actual = onAllNodes(hasText(ONE_OF_THREE) and SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back on the bar goes back to choosing something else`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(oneDartAimed, onChoose = { chosen += it.option }) }
        val expected = listOf(BACK_OPTION)

        // When
        onNodeWithText(BACK).performClick()
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc while aiming sleep goes back to choosing something else`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(aimingSleep, onChoose = { chosen += it.option }) }
        val expected = listOf(BACK_OPTION)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc with the chief picked while picking darts puts the pick away and goes nowhere back`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(oneDartAimed.copy(picked = THE_CHIEF), onChoose = { chosen += it.option }, onPickFighter = { picks += it }) }
        val expected = emptyList<Option.Id>() to listOf<ActorId?>(null)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        val actual = chosen.toList() to picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every dart at the chief its token on the board and in the turn order is read out as chosen three times`() = inADesktopWindow {
        // Given
        setContent { aPlay(everyDartAimed) }
        val expected = 2

        // When
        val actual = onAllNodesWithContentDescription(THE_CHIEF_CHOSEN_THRICE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val CAST = Option.Id("cast")
        val BACK_OPTION = Option.Id("back")
        const val ONE_OF_THREE = "1 of 3 chosen"
        const val CAST_THREE_DARTS = "Cast Magic Missile (3 of 3)"
        const val CHOOSE_SOMETHING_ELSE = "Choose something else"
        const val THE_CHIEF_CHOSEN_THRICE = "Goblin Chief, chosen 3 times"
    }
}
