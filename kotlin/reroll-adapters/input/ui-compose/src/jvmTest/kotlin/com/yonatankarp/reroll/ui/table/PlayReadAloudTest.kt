package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// What a screen reader is told of the game screen: the party under the plate, the page's buttons, what is said as it
// changes, and the seals of the number keys.
@OptIn(ExperimentalTestApi::class)
class PlayReadAloudTest {
    @Test
    fun `each of the party under the plate is read as one with its figure by its label`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("fight")) }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription("Ash, Hit points 9 of 12").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `save is read as saving the game`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road")) }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription("Save the game").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `that the run was saved is said when the reader is next free`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.Saved)) }
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText(SAVED).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending's title is said when the reader is next free`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("safe-road")) }
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText(THE_ROAD_IS_SAFE).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `how the story ended is said when the reader is next free`() = inADesktopWindow {
        // Given
        val counted = aWalkOnTheOldRoad(at = "safe-road").copy(tally = listOf(FOES_DEFEATED))
        setContent { aPlay(theOldRoadOn(Page.of(counted))) }
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText(FOES_DEFEATED, useUnmergedTree = false).fetchSemanticsNode().let { told ->
            generateSequence(told) { it.parent }.firstNotNullOfOrNull { it.config.getOrNull(SemanticsProperties.LiveRegion) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of thirteen choices the first twelve carry their number key's seal and the thirteenth none`() = inADesktopWindow {
        // Given
        val choices = (1..THIRTEEN).map { ChoiceGroup.Choice(Option.Id("way-$it"), "Way $it", null) }
        setContent { BookTheme { Column(Modifier.verticalScroll(rememberScrollState())) { ChoiceList(listOf(ChoiceGroup(null, choices)), emptySet(), {}) } } }
        val expected = (1..NINE).map(Int::toString) + listOf("0", "−", "=")

        // When
        val actual = ((1..THIRTEEN).map(Int::toString) + listOf("0", "−", "=")).filter { key ->
            onAllNodesWithText(key).fetchSemanticsNodes().isNotEmpty() || onAllNodesWithContentDescription(key).fetchSemanticsNodes().isNotEmpty()
        }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val SAVED = "Saved"
        const val THE_ROAD_IS_SAFE = "The Road Is Safe"
        const val FOES_DEFEATED = "3 foes defeated"
        const val NINE = 9
        const val THIRTEEN = 13
    }
}
