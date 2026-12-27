package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.ui.fixtures.ROAD_MAP_PICTURE
import com.yonatankarp.reroll.ui.fixtures.THE_FORD_PINNED
import com.yonatankarp.reroll.ui.fixtures.THE_VILLAGE_PINNED
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadCharted
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Scheme
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The old road's chart in the journal: the ford, where the party has been, and the village, where it has not.
@OptIn(ExperimentalTestApi::class)
class JournalMapTest {
    @Test
    fun `an adventure that draws no map has no map in its journal`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkOnTheOldRoad()), open = PlayScreen.Open.Journal)) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(PlayScreen.JournalTab.Map.label).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the map's tab sends up that the map is to be shown`() = inADesktopWindow {
        // Given
        val shown = mutableListOf<PlayScreen.JournalTab>()
        setContent { aPlay(theOldRoadCharted().copy(tab = PlayScreen.JournalTab.Story), onTab = { shown += it }) }
        val expected = listOf(PlayScreen.JournalTab.Map)

        // When
        onAllNodesWithText(PlayScreen.JournalTab.Map.label)[0].performClick()
        val actual = shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin is read out by its title where the party has been and by its number where it has not`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted()) }
        val expected = listOf(1, 1)

        // When
        val actual = listOf("${THE_FORD_PINNED.title}, $VISITED", "Place 2, $NOT_YET_VISITED")
            .map { onAllNodesWithContentDescription(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin pressed sends up its scene`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<Scene.Id>()
        setContent { aPlay(theOldRoadCharted(), onPin = { pressed += it }) }
        val expected = listOf(THE_VILLAGE_PINNED.scene)

        // When
        onNodeWithContentDescription("Place 2, $NOT_YET_VISITED").performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin taken by a screen reader sends up its scene`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<Scene.Id>()
        setContent { aPlay(theOldRoadCharted(), onPin = { pressed += it }) }
        val expected = listOf(THE_FORD_PINNED.scene)

        // When
        onNodeWithContentDescription("${THE_FORD_PINNED.title}, $VISITED").performSemanticsAction(SemanticsActions.OnClick)
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pin is centred on its place on the chart`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted()) }
        val chart = onNodeWithTag(MAP_CHART).fetchSemanticsNode().boundsInRoot
        // The ford 20% across and 45% down, the village 75% across and 30% down.
        val expected = listOf(chart.left + chart.width * 0.20f to chart.top + chart.height * 0.45f, chart.left + chart.width * 0.75f to chart.top + chart.height * 0.30f)
            .map { (x, y) -> x.roundToInt() to y.roundToInt() }

        // When
        val actual = listOf("${THE_FORD_PINNED.title}, $VISITED", "Place 2, $NOT_YET_VISITED").map { pin ->
            onNodeWithContentDescription(pin).fetchSemanticsNode().boundsInRoot.center.let { it.x.roundToInt() to it.y.roundToInt() }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chart keeps the shape of its picture`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted()) }
        val chart = onNodeWithTag(MAP_CHART).fetchSemanticsNode().boundsInRoot
        val expected = (chart.width * ROAD_MAP_PICTURE.height / ROAD_MAP_PICTURE.width).roundToInt()

        // When
        val actual = chart.height.roundToInt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chart shows its picture under the pins`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted()) }
        val expected = Scheme.Light.vellum

        // When
        val actual = onNodeWithTag(MAP_CHART).captureToImage().toPixelMap().let { it[it.width / 2, it.height / 2] }

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a pin is read out as a button`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted()) }
        val expected = Role.Button

        // When
        val actual = onNodeWithContentDescription("Place 2, $NOT_YET_VISITED").fetchSemanticsNode().config[SemanticsProperties.Role]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin with the keyboard's focus wears a ring it does not wear at rest`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted()) }
        val atRest = onNodeWithTag(MAP_CHART).captureToImage().toPixelMap().buffer
        val expected = false

        // When
        onNodeWithContentDescription("Place 2, $NOT_YET_VISITED").requestFocus()
        val focused = onNodeWithTag(MAP_CHART).captureToImage().toPixelMap().buffer
        val actual = focused.contentEquals(atRest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin is a fingertip across`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadCharted(), width = WidthClass.Phone) }
        val expected = 48.dp

        // When
        val actual = onNodeWithContentDescription("Place 2, $NOT_YET_VISITED").fetchSemanticsNode().let { node ->
            with(density) { minOf(node.size.width, node.size.height).toDp() }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pin chosen is marked chosen to a screen reader`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted(THE_FORD_PINNED.scene)) }
        val expected = listOf(true, false)

        // When
        val actual = listOf("${THE_FORD_PINNED.title}, $VISITED", "Place 2, $NOT_YET_VISITED").map {
            onNodeWithContentDescription(it).fetchSemanticsNode().config.getOrElse(SemanticsProperties.Selected) { false }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin chosen where the party has been tells its title and that they have been there`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted(THE_FORD_PINNED.scene)) }
        val expected = listOf(1, 1)

        // When
        val actual = listOf(THE_FORD_PINNED.title, BEEN_HERE).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin chosen where the party has not been tells only that, never the place's title`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted(THE_VILLAGE_PINNED.scene)) }
        // Once in the map's key, once for the pin chosen.
        val expected = listOf(0, 2)

        // When
        val actual = listOf(THE_VILLAGE_PINNED.title, NOT_YET_VISITED).map { onAllNodesWithText(it, substring = true).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no pin chosen the map asks for one`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted()) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(CHOOSE_A_PIN).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin where the party has been is solid and one where it has not is a hollow ring`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted()) }
        val expected = listOf(Scheme.Light.ink, Scheme.Light.parchment)

        // When
        val actual = listOf("${THE_FORD_PINNED.title}, $VISITED", "Place 2, $NOT_YET_VISITED").map { centreOf(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pin chosen is ringed in gold`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadCharted(THE_VILLAGE_PINNED.scene)) }
        val gold = Scheme.Light.gold
        val expected = listOf(true, false)

        // When
        val actual = listOf("Place 2, $NOT_YET_VISITED", "${THE_FORD_PINNED.title}, $VISITED").map { rimOf(it) == gold }

        // Then
        assertEquals(expected, actual)
    }

    /** The colour at the centre of the pin read out as [description]. */
    private fun ComposeUiTest.centreOf(description: String): Color {
        val drawn = onNodeWithContentDescription(description).captureToImage().toPixelMap()
        return drawn[drawn.width / 2, drawn.height / 2]
    }

    /** The colour just inside the outer edge of the mark of the pin read out as [description], straight above its centre. */
    private fun ComposeUiTest.rimOf(description: String): Color {
        val drawn = onNodeWithContentDescription(description).captureToImage().toPixelMap()
        val inset = with(density) { (Sizes.coin / 2 - Sizes.rule / 2).roundToPx() }
        return drawn[drawn.width / 2, drawn.height / 2 - inset]
    }
}
