package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Figures
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Odds
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

// Validator's extra checks of the fight rows (#416), each killing a mutant the first tests let live.
@OptIn(ExperimentalTestApi::class)
class ActionRowsMoreTest {
    private val theTurn = Page.of(aWalkInTheFight())
    private val theFight = theOldRoadOn(theTurn)
    private val dagger = theTurn.choices.first { it.title == "Attacks" }.choices.first()
    private val fireBolt = theTurn.choices.flatMap { it.choices }.first { it.figures?.name == "Fire Bolt" }
    private val mageArmor = ChoiceGroup.Choice(Option.Id("spell:mage-armor|player"), "Mage Armor: Corin Vale", null, Figures("Mage Armor"))
    private val rayOfFrostInItsPlace = fireBolt.copy(
        option = Option.Id("spell:ray-of-frost|chief"), label = "Ray of Frost: Goblin Chief", detail = "A ray.",
        figures = Figures("Ray of Frost", "60 ft", Odds.Bonus(5), "1d8 cold"),
    )

    @Test
    fun `a figured row with neither reach nor effect shows its name alone`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(theTurn.copy(choices = listOf(ChoiceGroup("Spells", listOf(mageArmor)))))) }
        val expected = listOf("Mage Armor")

        // When
        val actual = rowTextsOf(firstRow())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a figured row without a detail has no disclosure`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(theTurn.copy(choices = listOf(ChoiceGroup("Spells", listOf(mageArmor)))))) }
        val expected = 0

        // When
        val actual = onAllNodes(hasContentDescription(MORE_ABOUT, substring = true)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rows disclosure is read as a button`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = Role.Button

        // When
        val actual = onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").fetchSemanticsNode().config[SemanticsProperties.Role]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the group with a note carries it in its heading`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf(1, 1, 1)

        // When
        val actual = listOf("Attacks", "Cantrips", "Level 1 spells · 2 slots").map { heading ->
            onAllNodes(hasText(heading) and !hasAnyAncestor(hasTestTag(CHOICE_ROW))).fetchSemanticsNodes().size
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a figured row that ends the adventure says so`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(theTurn.copy(endsEarly = setOf(dagger.option)))) }
        val expected = listOf("Throw Dagger", "20/60 ft · 1d4+2 piercing · a long shot", ENDS_HERE, "+4")

        // When
        val actual = rowTextsOf(firstRow())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opened rows detail does not stay open for another action drawn in its place`() = onAPhone {
        // Given
        var turn by mutableStateOf(theFight)
        setContent { aPlay(turn, WidthClass.Phone) }
        onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performScrollTo().performClick()
        waitForIdle()
        val expected = emptyList<String>()

        // When
        turn = theOldRoadOn(theTurn.copy(choices = theTurn.choices.map { group -> ChoiceGroup(group.title, group.choices.map { if (it == fireBolt) rayOfFrostInItsPlace else it }, group.note) }))
        waitForIdle()
        val actual = detailsShown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opening a rows disclosure turns its mark`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val disclosure = onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performScrollTo()
        waitForIdle()
        val before = markOf(disclosure)

        // When
        disclosure.performClick()
        waitForIdle()
        val actual = markOf(disclosure) != before

        // Then
        assertEquals(true, actual)
    }

    /** The pixels of the mark at the middle of [disclosure], inside the ring its focus may draw. */
    private fun ComposeUiTest.markOf(disclosure: SemanticsNodeInteraction): List<Color> {
        val picture = disclosure.captureToImage().toPixelMap()
        val half = with(density) { Sizes.icon.toPx() / 2 }.toInt()
        val (x, y) = picture.width / 2 to picture.height / 2
        return (y - half until y + half).flatMap { row -> (x - half until x + half).map { picture[it, row] } }
    }

    @Test
    fun `a screen reader is not read a rows hidden detail`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = false

        // When
        val said = onNode(hasTestTag(CHOICE_ROW) and hasAnyDescendant(hasText("Fire Bolt")), useUnmergedTree = true)
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        val actual = said.contains(requireNotNull(fireBolt.detail))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opened rows detail does not stay open for another action with the same detail drawn in its place`() = onAPhone {
        // Given
        var turn by mutableStateOf(theFight)
        setContent { aPlay(turn, WidthClass.Phone) }
        onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performScrollTo().performClick()
        waitForIdle()
        val expected = emptyList<String>()

        // When
        val other = rayOfFrostInItsPlace.copy(detail = fireBolt.detail)
        turn = theOldRoadOn(theTurn.copy(choices = theTurn.choices.map { group -> ChoiceGroup(group.title, group.choices.map { if (it == fireBolt) other else it }, group.note) }))
        waitForIdle()
        val actual = detailsShown()

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.detailsShown(): List<String> =
        onAllNodesWithTag(CHOICE_DETAIL, useUnmergedTree = true).fetchSemanticsNodes().map(::wordsOf)

    private fun wordsOf(node: SemanticsNode): String = node.config[SemanticsProperties.Text].joinToString { it.text }

    private fun ComposeUiTest.firstRow() = onAllNodesWithTag(CHOICE_ROW).onFirst().fetchSemanticsNode()

    private fun ComposeUiTest.rowTextsOf(row: SemanticsNode): List<String> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { node -> generateSequence(node.parent) { it.parent }.any { it.id == row.id } }
            .map(::wordsOf)
            .filter { it.isEmpty() || !it.all(Char::isDigit) } // a seal is a lone digit, odds such as "+4" are not
}
