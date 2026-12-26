package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.ui.fixtures.AtTextSize
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkWhileShieldIsAsked
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.longer
import com.yonatankarp.reroll.ui.fixtures.textsThatDoNotFit
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's first turn in the fight on the road as the old game recorded it: each action a row of the
// list on the DM's screen, the reaction prompt and the spells drawn with the same row, and every row's words fitting
// with names as long as the mocks' stress list gives, on a desktop and a phone, at the regular and the largest text.
@OptIn(ExperimentalTestApi::class)
class ActionRowsTest {
    private val theTurn = Page.of(aWalkInTheFight())
    private val theFight = theOldRoadOn(theTurn)
    private val dagger = theTurn.choices.first { it.title == ATTACKS }.choices.first()

    @Test
    fun `a row shows the actions words and small print as the view gives them`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf(dagger.label, requireNotNull(dagger.detail))

        // When
        val actual = rowTextsOf(firstRow())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing a row sends that actions choice`() = inADesktopWindow {
        // Given
        val sent = mutableListOf<ChoiceGroup.Choice>()
        setContent { aPlay(theFight, onChoose = { sent += it }) }
        val expected = listOf(dagger)

        // When
        onNodeWithText(dagger.label).performClick()
        waitForIdle()
        val actual = sent.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the second number key picks the second row`() = inADesktopWindow {
        // Given
        val sent = mutableListOf<ChoiceGroup.Choice>()
        setContent { aPlay(theFight, onChoose = { sent += it }) }
        waitForIdle()
        val expected = listOf(theFight.numbered[1])

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Two) }
        waitForIdle()
        val actual = sent.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop each row names the number key that picks it`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf("1", dagger.label, requireNotNull(dagger.detail))

        // When
        val actual = rowTextsOf(firstRow(), seals = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where no key is named no row names one`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = emptyList<String>()

        // When
        val actual = onAllNodes(hasAnyAncestor(hasTestTag(CHOICE_ROW)) and SEAL_DIGIT, useUnmergedTree = true).fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the reaction prompt draws its choices with the actions row`() = inADesktopWindow {
        // Given
        val asked = Page.of(aWalkWhileShieldIsAsked())
        setContent { aPlay(theOldRoadOn(asked)) }
        val expected = asked.choices.flatMap { it.choices }.map { it.label }

        // When
        val actual = rowLabels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spells are drawn with the actions row`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val spells = theFight.listed.filter { it.title in SPELL_GROUPS }.flatMap { it.choices }.map { it.label }
        val expected = spells

        // When
        val actual = rowLabels().filter { it in spells }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `long names fit their rows on a desktop`() = inADesktopWindow { assertTheRowsFit(WidthClass.Desktop, TextSize.Regular) }

    @Test
    fun `long names fit their rows on a desktop at the largest text`() = inADesktopWindow { assertTheRowsFit(WidthClass.Desktop, TextSize.Largest) }

    @Test
    fun `long names fit their rows on a phone`() = onAPhone { assertTheRowsFit(WidthClass.Phone, TextSize.Regular) }

    @Test
    fun `long names fit their rows on a phone at the largest text`() = onAPhone { assertTheRowsFit(WidthClass.Phone, TextSize.Largest) }

    @Test
    fun `on a phone at the largest text the turns end stays in reach and every row can be scrolled to`() = onAPhone {
        // Given
        setContent { AtTextSize(TextSize.Largest) { aPlay(stressed(), WidthClass.Phone) } }
        val end = requireNotNull(theFight.endTurn)
        val last = stressed().listed.last().choices.last()
        val expected = listOf(true, true, true)

        // When
        val window = onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val endRow = onNodeWithText(end.label).getUnclippedBoundsInRoot()
        onNodeWithText(last.label).performScrollTo()
        waitForIdle()
        val lastRow = onNodeWithText(last.label).getUnclippedBoundsInRoot()
        val actual = listOf(
            endRow.bottom <= window.bottom && endRow.top >= window.top,
            onNodeWithText(end.label).fetchSemanticsNode().let { it.size.height >= with(density) { Sizes.fingertip.roundToPx() } },
            lastRow.bottom <= window.bottom && lastRow.top >= window.top,
        )

        // Then
        assertEquals(expected, actual)
    }

    /** The stressed fight drawn at [width] and [size]: no word of any row overflows its box or lies over another's. */
    private fun ComposeUiTest.assertTheRowsFit(width: WidthClass, size: TextSize) {
        // Given
        setContent { AtTextSize(size) { aPlay(stressed(), width) } }
        waitForIdle()
        val expected = emptyList<String>()

        // When
        val actual = textsThatDoNotFit(inside = CHOICE_ROW)

        // Then
        assertEquals(expected, actual, "at $width, $size")
    }

    /** The fight with every row's words made as long as the mocks' stress list makes them. */
    private fun stressed(): PlayScreen = theOldRoadOn(
        theTurn.copy(
            choices = theTurn.choices.map { group ->
                ChoiceGroup(group.title, group.choices.map { it.copy(label = longer(it.label), detail = it.detail?.let(::longer)) })
            },
        ),
    )

    private fun ComposeUiTest.firstRow() = onAllNodesWithTag(CHOICE_ROW).onFirst().fetchSemanticsNode()

    /** The words drawn in [row], its seal's key among them only where [seals] is true. */
    private fun ComposeUiTest.rowTextsOf(row: SemanticsNode, seals: Boolean = false): List<String> =
        onAllNodes(HAS_LAYOUT, useUnmergedTree = true).fetchSemanticsNodes()
            .filter { node -> generateSequence(node.parent) { it.parent }.any { it.id == row.id } }
            .map { it.config[SemanticsProperties.Text].joinToString { it.text } }
            .filter { seals || it.toIntOrNull() == null }

    /** The labels of the rows drawn, in order. */
    private fun ComposeUiTest.rowLabels(): List<String> = onAllNodesWithTag(CHOICE_ROW).fetchSemanticsNodes()
        .map { row -> row.config[SemanticsProperties.Text].map { it.text }.first { it.toIntOrNull() == null } }

    private companion object {
        const val ATTACKS = "Attacks"

        /** The groups of a fight's spells, as the recorded turn heads them. */
        val SPELL_GROUPS = setOf("Cantrips", "Level 1 spells")

        val HAS_LAYOUT = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)

        /** A seal's key: a lone digit drawn as words. */
        val SEAL_DIGIT = SemanticsMatcher("is a lone digit") { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }?.let { it.length == 1 && it[0].isDigit() } == true
        }
    }
}
