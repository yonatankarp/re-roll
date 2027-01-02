package com.yonatankarp.reroll.ui.sheet

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.ASH
import com.yonatankarp.reroll.ui.fixtures.CLOSE
import com.yonatankarp.reroll.ui.fixtures.STOW_THE_SHORTBOW
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_CHANGING_GEAR
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_IN_A_FIGHT
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.answerOf
import com.yonatankarp.reroll.ui.fixtures.focusedLabel
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.SHIELD
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test
import kotlin.test.assertEquals

// The party's sheets in their drawer over the old road, as recorded of Corin Vale's party in the goblin
// ambush's first fight and as it changed gear after it.
@OptIn(ExperimentalTestApi::class)
class SheetDrawerTest {
    private fun theParty(party: List<Sheet>, sheet: ActorId? = null) =
        theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = party)), open = PlayScreen.Open.Party).copy(sheet = sheet)

    private val tabs = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Test
    fun `the party's sheets are tabs, the player's first`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) }
        val expected = listOf("Corin Vale", "Tobin", "Bram", "Oren")

        // When
        val actual = onAllNodes(tabs).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].single().text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend's tab sends up the sheet to show`() = inADesktopWindow {
        // Given
        val shown = mutableListOf<ActorId>()
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT), onSheet = { shown += it }) }
        val expected = listOf(ActorId("companion-2"))

        // When
        onNode(tabs and hasText("Bram")).performClick()
        val actual = shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the sheet shown is read out as selected`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT, sheet = ActorId("companion-1"))) }
        val expected = listOf(false, true, false, false)

        // When
        val actual = onAllNodes(tabs).fetchSemanticsNodes().map { it.config.getOrElse(SemanticsProperties.Selected) { false } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drawer shows the sheet turned to`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT, sheet = ActorId("companion-1"))) }
        val expected = listOf("Tobin")

        // When
        val actual = onAllNodes(isHeading() and hasText("Tobin")).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].single().text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drawer shows the player's sheet when the sheet turned to is no longer in the party`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT, sheet = ActorId("companion-9"))) }
        val expected = 1

        // When
        val actual = onAllNodes(isHeading() and hasText("Corin Vale")).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party of one has no tabs`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(listOf(ASH))) }
        val expected = 0

        // When
        val actual = onAllNodes(tabs).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party of one gives the keyboard to the drawer's close as it opens`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(listOf(ASH))) }
        val expected = listOf(CLOSE)

        // When
        waitForIdle()
        val actual = focusedLabel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the drawer is as wide as the window and stands at its foot`() = onAPhone {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT), width = WidthClass.Phone) }
        waitForIdle()
        val window = onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val expected = Triple(window.left, window.right, window.bottom)

        // When
        val drawer = onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, PARTY)).getUnclippedBoundsInRoot()
        val actual = Triple(drawer.left, drawer.right, drawer.bottom)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sheet's words, such as what it concentrates on, are shown under its title`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT, sheet = ActorId("companion-1"))) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("concentrating on Bless · Bless").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section with no rows is not drawn`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) }
        val expected = listOf(1, 0)

        // When
        val actual = listOf("Spellcasting", "Rituals").map { onAllNodes(isHeading() and hasText(it)).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row the sheet pictures is drawn with its picture before its label, and a row it does not without one`() = inADesktopWindow {
        // Given
        val corin = THE_PARTY_IN_A_FIGHT.first()
        val sections = corin.sections.map { section ->
            val rows = section.rows.map { if (section.title == "Equipment" && it.label == "Dagger") it.copy(icon = Icon.Weapon) else it }
            Sheet.Section(section.title, section.layout, section.mark, rows)
        }
        val pictured = Sheet(corin.actor, corin.title, corin.subtitle, corin.summary, corin.tags, sections)
        setContent { aPlay(theParty(listOf(pictured))) }
        val expected = 1

        // When
        val actual = onAllNodes(hasTestTag(ROW_ICON), useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop two lists or marks one after the other stand side by side`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) }
        val expected = listOf(true, true, false, false)

        // When
        val actual = listOf("Equipment" to "Saving throws", "Skills" to "Senses", "Combat" to "Abilities", "Abilities" to "Equipment").map { (left, right) ->
            headingTop(left) == headingTop(right)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone each section stands under the one before`() = onAPhone {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT), width = WidthClass.Phone) }
        waitForIdle()
        val expected = true

        // When
        val actual = headingTop("Skills") > headingTop("Saving throws")

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.headingTop(title: String) = onNode(isHeading() and hasText(title)).getUnclippedBoundsInRoot().top

    @Test
    fun `a tile reads its label, its value and its note together`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) }
        val expected = listOf("Hit Points", "8", "of 8")

        // When
        val actual = onNode(hasText("Hit Points")).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the abilities stand side by side on shields, all in one row`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) }
        val expected = listOf(topOf("STR"))

        // When
        val actual = ABILITIES.map { topOf(it) }.distinct()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ability is drawn as a shield`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) }
        val expected = ABILITIES.size

        // When
        val actual = onAllNodes(hasTestTag(SHIELD)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield reads its label, its value and its note together`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) }
        val expected = listOf("INT", "+3", "17")

        // When
        val actual = onAllNodes(hasText("INT")).onFirst().fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a party of four keeps every ribbon in view, clear of the close`() = onAPhone {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT), width = WidthClass.Phone) }
        waitForIdle()
        val expected = true

        // When
        val close = onNodeWithContentDescription(CLOSE).getUnclippedBoundsInRoot().left
        val actual = THE_FOUR.all { onNode(tabs and hasText(it)).getUnclippedBoundsInRoot().right <= close }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each marked row is read out as the section's mark, and no other`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) }
        val expected = listOf("Intelligence", "Wisdom", "Arcana", "History", "Insight", "Investigation", "Perception")

        // When
        val actual = onAllNodesWithContentDescription("proficient").fetchSemanticsNodes().map { node ->
            node.config[SemanticsProperties.Text][1].text
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row with more to it is drawn after the rows with none, each in the system's order`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_CHANGING_GEAR)) }
        val expected = listOf("Shortbow", "Scale Mail (can't use)", "Spell Scroll (Magic Missile)", "Potion of Healing", "Ring of Protection")

        // When
        val actual = expected.sortedBy { topOf(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barred row stays among the rows with more to it, though it shows only why`() = inADesktopWindow {
        // Given
        val player = THE_PARTY_CHANGING_GEAR.first()
        val attacks = Sheet.Section(
            "Attacks and actions",
            Sheet.Section.Layout.List,
            null,
            listOf(
                Sheet.Row("Quarterstaff", "+5, 1d6+3 bludgeoning", detail = "Versatile"),
                Sheet.Row("Martial Arts", "", barred = "Not while wearing armour"),
                Sheet.Row("Dash", "Action"),
            ),
        )
        val barred = Sheet(player.actor, player.title, player.subtitle, player.summary, player.tags, listOf(attacks) + player.sections)
        setContent { aPlay(theParty(listOf(barred) + THE_PARTY_CHANGING_GEAR.drop(1))) }
        val expected = listOf("Dash", "Quarterstaff", "Martial Arts")

        // When
        val actual = expected.sortedBy { topOf(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what more a row has is folded away until the row is pressed`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_IN_A_FIGHT)) }
        val more = "If Magic Missile is on your spell list, reading it casts the spell without a spell slot, and the scroll crumbles to dust."
        val expected = listOf(0 to HIDDEN, 1 to SHOWN)

        // When
        val folded = onAllNodesWithText(more).fetchSemanticsNodes().size to stateOf("Spell Scroll (Magic Missile)")
        onAllNodesWithText("Spell Scroll (Magic Missile)", substring = true).onFirst().performScrollTo().performClick()
        val actual = listOf(folded, onAllNodesWithText(more).fetchSemanticsNodes().size to stateOf("Spell Scroll (Magic Missile)"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer a row offers sends it up when pressed`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Sheet.Answer>()
        setContent { aPlay(theParty(THE_PARTY_CHANGING_GEAR), onAnswer = { given += it }) }
        val expected = listOf(answerOf(THE_PARTY_CHANGING_GEAR, STOW_THE_SHORTBOW))

        // When
        onNodeWithContentDescription("Stow Shortbow").performScrollTo().performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer a row shows but does not offer is read out as unavailable with its hint and sends nothing`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Sheet.Answer>()
        setContent { aPlay(theParty(THE_PARTY_CHANGING_GEAR), onAnswer = { given += it }) }
        val drink = hasContentDescription("Drink Potion of Healing: Already at full health")
        val expected = true to emptyList<Sheet.Answer>()

        // When
        onNode(drink).performScrollTo().performClick()
        val actual = (SemanticsProperties.Disabled in onNode(drink).fetchSemanticsNode().config) to given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hint of an answer not offered is shown beside the row, and none of one offered`() = inADesktopWindow {
        // Given
        setContent { aPlay(theParty(THE_PARTY_CHANGING_GEAR)) }
        val expected = listOf(1, 0)

        // When
        val actual = listOf("Already at full health", "Attune where the party can rest").map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val ABILITIES = listOf("STR", "DEX", "CON", "INT", "WIS", "CHA")
        val THE_FOUR = listOf("Corin Vale", "Tobin", "Bram", "Oren")
    }

    /** What the first row whose label holds [label], the one in the sheet's equipment, says of what more it has: shown or hidden. */
    private fun ComposeUiTest.stateOf(label: String): String =
        onAllNodesWithText(label, substring = true).onFirst().fetchSemanticsNode().config[SemanticsProperties.StateDescription]

    /** Where the first row whose label holds [label], the one in the sheet's equipment, starts. */
    private fun ComposeUiTest.topOf(label: String): Dp = onAllNodesWithText(label, substring = true).onFirst().getUnclippedBoundsInRoot().top
}
