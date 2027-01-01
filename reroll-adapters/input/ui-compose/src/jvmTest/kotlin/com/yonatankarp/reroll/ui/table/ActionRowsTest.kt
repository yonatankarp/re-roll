package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Figures
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Odds
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.AtTextSize
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkWhileShieldIsAsked
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.longer
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.shownAs
import com.yonatankarp.reroll.ui.fixtures.textsThatDoNotFit
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's first turn in the fight on the road as recorded: each action a row of the
// list on the DM's screen, the reaction prompt and the spells drawn with the same row, and every row's words fitting
// with names as long as the mocks' stress list gives, on a desktop and a phone, at the regular and the largest text.
// Its attacks and spells are figured (#416): the name, reach and effect, and odds as columns, the detail behind the row's
// own disclosure, the tactics drawn as before, and a group's heading carrying its note. The dagger thrown at the chief
// beyond its 20 feet has Disadvantage, a long shot, told in words after the effect (slice 6).
@OptIn(ExperimentalTestApi::class)
class ActionRowsTest {
    private val theTurn = Page.of(aWalkInTheFight())
    private val theFight = theOldRoadOn(theTurn)
    private val dagger = theTurn.choices.first { it.title == ATTACKS }.choices.first()
    private val dash = theTurn.choices.flatMap { it.choices }.first { it.label.startsWith("Dash") }
    private val fireBolt = theTurn.choices.flatMap { it.choices }.first { it.figures?.name == "Fire Bolt" }

    @Test
    fun `a row without figures shows its words and small print as the view gives them`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf(dash.label, requireNotNull(dash.detail))

        // When
        val actual = rowTextsOf(rowOf(dash.label))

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
        onNodeWithText(requireNotNull(dagger.figures).name).performClick()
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
        val expected = listOf("1", "Throw Dagger", "20/60 ft · 1d4+2 piercing · a long shot", "+4")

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
        val expected = asked.choices.flatMap { it.choices }.map { it.shownAs }

        // When
        val actual = rowLabels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spells are drawn with the actions row`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val spells = theFight.listed.filter { it.title in SPELL_GROUPS }.flatMap { it.choices }.map { it.shownAs }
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

    @Test
    fun `odds are written with their sign or as a save`() {
        // Given
        val odds = listOf(Odds.Bonus(4), Odds.Bonus(0), Odds.Bonus(-1), Odds.Save(13, "Dex"))
        val expected = listOf("+4", "+0", "\u22121", "DC 13 Dex")

        // When
        val actual = odds.map(::written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row with figures shows its name, its reach and effect, and its odds at the trailing edge`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf(listOf("Throw Dagger", "20/60 ft · 1d4+2 piercing · a long shot", "+4"), true)

        // When
        val texts = textNodesOf(firstRow())
        val odds = texts.last().boundsInRoot
        val actual = listOf(texts.map(::wordsOf), texts.dropLast(1).all { it.boundsInRoot.right <= odds.left })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a screen reader reads a figured rows full label and its figures`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val label = theTurn.choices.first().choices.first().label
        val expected = listOf("$label, 20/60 ft, 1d4+2 piercing, +4, a long shot")

        // When
        val actual = firstRow().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foes row has no odds`() = inADesktopWindow {
        // Given
        val scimitar = ChoiceGroup.Choice(
            Option.Id("weapon:srd52:item/scimitar|player"), "Scimitar: Corin Vale (8 HP)", null,
            Figures("Scimitar", "5 ft", null, "1d6+2 slashing"),
        )
        setContent { aPlay(theOldRoadOn(theTurn.copy(choices = listOf(ChoiceGroup(ATTACKS, listOf(scimitar)))))) }
        val expected = listOf("Scimitar", "5 ft · 1d6+2 slashing")

        // When
        val actual = rowTextsOf(firstRow())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rows detail is hidden until its disclosure is opened and again once it is closed, and neither chooses`() = onAPhone {
        // Given
        val sent = mutableListOf<ChoiceGroup.Choice>()
        setContent { aPlay(theFight, WidthClass.Phone, onChoose = { sent += it }) }
        val expected = listOf(emptyList(), listOf(requireNotNull(fireBolt.detail)), emptyList(), emptyList<Any>())

        // When
        val before = detailsShown()
        onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performScrollTo().performClick()
        waitForIdle()
        val opened = detailsShown()
        onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performClick()
        waitForIdle()
        val actual = listOf(before, opened, detailsShown(), sent.toList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rows disclosure is a fingertips target read as hidden then shown`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val disclosure = onNodeWithContentDescription("$MORE_ABOUT Fire Bolt")
        val fingertip = with(density) { Sizes.fingertip.roundToPx() }
        val expected = listOf(true, DETAIL_HIDDEN, DETAIL_SHOWN)

        // When
        val big = disclosure.fetchSemanticsNode().size.let { it.width >= fingertip && it.height >= fingertip }
        val closed = disclosure.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        disclosure.performScrollTo().performClick()
        waitForIdle()
        val open = disclosure.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        val actual = listOf(big, closed, open)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop pointing at a row shows its detail`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf(requireNotNull(fireBolt.detail))

        // When
        onNode(hasTestTag(CHOICE_ROW) and hasAnyDescendant(hasText("Fire Bolt")), useUnmergedTree = true).performMouseInput { moveTo(center) }
        waitForIdle()
        val actual = detailsShown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping to a row with the keyboard shows its detail`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf(requireNotNull(fireBolt.detail))

        // When
        onNode(hasTestTag(CHOICE_ROW) and hasAnyDescendant(hasText("Fire Bolt")), useUnmergedTree = true).requestFocus()
        waitForIdle()
        val actual = detailsShown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a figured rows hairline runs on under its disclosure`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        waitForIdle()
        val row = rowOf("Fire Bolt").boundsInRoot
        val picture = onAllNodes(isRoot()).onFirst().captureToImage().toPixelMap()
        val y = (row.bottom - 1).toInt()
        val expected = picture[(row.left + row.width / 2).toInt(), y]

        // When
        val actual = picture[(row.right + with(density) { Sizes.fingertip.toPx() } / 2).toInt(), y]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rows aim is drawn after its name`() = inADesktopWindow {
        // Given
        val missile = ChoiceGroup.Choice(
            Option.Id("spell:srd52:spell/magic-missile|all"), "Magic Missile: lowest HP first", null,
            Figures("Magic Missile", "120 ft", null, "3 × 1d4+1 force", aim = "lowest HP first"),
        )
        setContent { aPlay(theOldRoadOn(theTurn.copy(choices = listOf(ChoiceGroup(ATTACKS, listOf(missile)))))) }
        val expected = listOf("Magic Missile lowest HP first", "120 ft · 3 × 1d4+1 force")

        // When
        val actual = rowTextsOf(firstRow())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rows aim is set smaller than its name`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val layouts = mutableListOf<TextLayoutResult>()
        val missile = onAllNodes(hasText("Magic Missile lowest HP first"), useUnmergedTree = true).onFirst().fetchSemanticsNode()
        val _ = missile.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val input = layouts.single().layoutInput
        val aimStarts = "Magic Missile ".length

        // When
        val aim = input.text.spanStyles.single { it.start == aimStarts }.item.fontSize
        val actual = aim < input.style.fontSize

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `a row without an aim shows its name alone`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = "Throw Dagger"

        // When
        val actual = rowTextsOf(firstRow()).first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the three magic missile rows read apart`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val missiles = theTurn.choices.flatMap { it.choices }.filter { it.figures?.name == "Magic Missile" }
        val expected = 3

        // When
        val actual = missiles.map { rowTextsOf(rowOf(it)).first() }.toSet().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opening a rows detail keeps its odds level with its name`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performScrollTo()
        waitForIdle()
        val expected = oddsBelowName()

        // When
        onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performClick()
        waitForIdle()
        onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performScrollTo()
        waitForIdle()
        val actual = oddsBelowName()

        // Then
        assertEquals(expected, actual, 1f)
    }

    /** How far Fire Bolt's odds sit below its name's top. */
    private fun ComposeUiTest.oddsBelowName(): Float {
        val texts = textNodesOf(rowOf(fireBolt))
        return texts.first { wordsOf(it) == "+5" }.boundsInRoot.top - texts.first().boundsInRoot.top
    }

    @Test
    fun `a groups heading carries its note`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("Level 1 spells · 2 slots").fetchSemanticsNodes().size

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

    /** The fight of [turn] with every row's words, its figures' among them, made as long as the mocks' stress list makes them. */
    private fun stressed(turn: Page = theTurn): PlayScreen = theOldRoadOn(
        turn.copy(
            choices = turn.choices.map { group ->
                ChoiceGroup(
                    group.title,
                    group.choices.map {
                        it.copy(
                            label = longer(it.label),
                            detail = it.detail?.let(::longer),
                            figures = it.figures?.let { f ->
                                f.copy(name = longer(f.name), reach = f.reach?.let(::longer), effect = f.effect?.let(::longer), aim = f.aim?.let(::longer))
                            },
                        )
                    },
                    group.note,
                )
            },
        ),
    )

    /** The words of the details shown, in order. */
    private fun ComposeUiTest.detailsShown(): List<String> =
        onAllNodesWithTag(CHOICE_DETAIL, useUnmergedTree = true).fetchSemanticsNodes().map(::wordsOf)

    /** The row of [choice], found by its full label as it is read out. */
    private fun ComposeUiTest.rowOf(choice: ChoiceGroup.Choice): SemanticsNode = onAllNodesWithTag(CHOICE_ROW).fetchSemanticsNodes()
        .first { row -> row.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it.startsWith(choice.label + ",") } }

    /** The row whose words include [label]. */
    private fun ComposeUiTest.rowOf(label: String): SemanticsNode = onAllNodesWithTag(CHOICE_ROW).fetchSemanticsNodes()
        .first { row -> row.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == label } }

    private fun wordsOf(node: SemanticsNode): String = node.config[SemanticsProperties.Text].joinToString { it.text }

    /** The nodes of words drawn in [row], in order, its seal's key left out. */
    private fun ComposeUiTest.textNodesOf(row: SemanticsNode): List<SemanticsNode> =
        onAllNodes(HAS_LAYOUT, useUnmergedTree = true).fetchSemanticsNodes()
            .filter { node -> generateSequence(node.parent) { it.parent }.any { it.id == row.id } }
            .filter { node -> !wordsOf(node).all(Char::isDigit) } // a seal, not odds such as "+4"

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
