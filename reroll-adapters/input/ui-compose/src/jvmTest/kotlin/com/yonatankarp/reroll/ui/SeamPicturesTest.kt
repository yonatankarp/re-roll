package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.fixtures.LONG_REST
import com.yonatankarp.reroll.ui.fixtures.SHORT_REST
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_IN_A_FIGHT
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.paper
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test

/**
 * What the seam teaches the screens, as pictures at a desktop's 1280 by 800 and a phone's 400 by 860: the party's sheet
 * with each thing carried pictured and its abilities on their shields, a fight's rolls led by their dice under round heads, the story with each event's
 * picture, the camp with its rests in full, and a trade told at the stall with Undo. The screens are built by hand on
 * the recorded data, since the recordings hold none of it. Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class SeamPicturesTest {
    private fun ComposeUiTest.drawn(screen: PlayScreen, width: WidthClass) =
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(screen, width = width) } }

    @Test
    fun `the sheet with each thing carried pictured on a desktop`() = inADesktopWindow {
        // Given
        val expected = "seam-sheet-desktop"

        // When
        drawn(PICTURED_SHEET, WidthClass.Desktop)
        onAllNodesWithText(SCROLL, substring = true).onFirst().performScrollTo()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the sheet with each thing carried pictured on a phone`() = onAPhone {
        // Given
        val expected = "seam-sheet-phone"

        // When
        drawn(PICTURED_SHEET, WidthClass.Phone)
        onAllNodesWithText(SCROLL, substring = true).onFirst().performScrollTo()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the abilities on their shields on a desktop`() = inADesktopWindow {
        // Given
        val expected = "seam-shields-desktop"

        // When
        drawn(PICTURED_SHEET, WidthClass.Desktop)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the abilities on their shields on a phone`() = onAPhone {
        // Given
        val expected = "seam-shields-phone"

        // When
        drawn(PICTURED_SHEET, WidthClass.Phone)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a fight's rolls on a desktop`() = inADesktopWindow {
        // Given
        val expected = "seam-rolls-desktop"

        // When
        drawn(FIGHT_ROLLS, WidthClass.Desktop)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a fight's rolls on a phone`() = onAPhone {
        // Given
        val expected = "seam-rolls-phone"

        // When
        drawn(FIGHT_ROLLS, WidthClass.Phone)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a fight's story on a desktop`() = inADesktopWindow {
        // Given
        val expected = "seam-story-desktop"

        // When
        drawn(FIGHT_STORY, WidthClass.Desktop)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a fight's story on a phone`() = onAPhone {
        // Given
        val expected = "seam-story-phone"

        // When
        drawn(FIGHT_STORY, WidthClass.Phone)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the camp with its rests in full on a desktop`() = inADesktopWindow {
        // Given
        val expected = "seam-camp-desktop"

        // When
        drawn(FULL_CAMP, WidthClass.Desktop)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the camp with its rests in full on a phone`() = onAPhone {
        // Given
        val expected = "seam-camp-phone"

        // When
        drawn(FULL_CAMP, WidthClass.Phone)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a trade told at the stall on a desktop`() = inADesktopWindow {
        // Given
        val expected = "seam-trade-desktop"

        // When
        drawn(A_TRADE_TOLD, WidthClass.Desktop)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a trade told at the stall on a phone`() = onAPhone {
        // Given
        val expected = "seam-trade-phone"

        // When
        drawn(A_TRADE_TOLD, WidthClass.Phone)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private companion object {
        /** The last thing Corin Vale carries that is pictured, scrolled to so the sheet's pictured gear is in view under its shields. */
        const val SCROLL = "Spell Scroll (Magic Missile)"

        /** Corin Vale's sheet in the fight, the dagger and the bow pictured as weapons and the scroll as gear. */
        val PICTURED_SHEET: PlayScreen = run {
            val corin = THE_PARTY_IN_A_FIGHT.first()
            val pictures = mapOf("Dagger" to Icon.Weapon, "Shortbow" to Icon.Weapon, "Spell Scroll (Magic Missile)" to Icon.Gear)
            val sections = corin.sections.map { section ->
                val rows = if (section.title == "Equipment") section.rows.map { it.copy(icon = pictures[it.label]) } else section.rows
                Sheet.Section(section.title, section.layout, section.mark, rows)
            }
            val pictured = Sheet(corin.actor, corin.title, corin.subtitle, corin.summary, corin.tags, sections)
            theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = listOf(pictured) + THE_PARTY_IN_A_FIGHT.drop(1))), open = PlayScreen.Open.Party)
        }

        /** Two rounds of the fight on the road: hits and a miss, a foe's blow and its damage, and a save. */
        val FIGHT_ROLLS: PlayScreen = theOldRoadOn(
            Page.of(
                aWalkIntoTheFight().copy(
                    rolls = listOf(
                        listOf(
                            Roll("Corin Vale", "Fire Bolt → Goblin Warrior", "14 + 5 = 19 vs AC 15", Roll.Outcome.Hit, Roll.Kept(20, 14), round = 1),
                            Roll("Goblin Warrior", "Scimitar → Ash", "17 + 4 = 21 vs AC 16", Roll.Outcome.Hit, Roll.Kept(20, 17), foe = true, round = 1),
                            Roll("Ash", "Scimitar → Goblin Warrior", "3 + 5 = 8 vs AC 15", Roll.Outcome.Miss, Roll.Kept(20, 3), round = 2),
                            Roll("Wren", "Dexterity saving throw", "12 + 2 = 14 vs DC 13", Roll.Outcome.Success, Roll.Kept(20, 12), round = 2),
                            Roll("Goblin Warrior", "Damage → Ash", "5 slashing", Roll.Outcome.None, foe = true, round = 2),
                        ),
                    ),
                ),
            ),
            open = PlayScreen.Open.Journal,
        ).copy(tab = PlayScreen.JournalTab.Rolls)

        /** The story of the fight on the road, each attack's event pictured, under the round it happened in. */
        val FIGHT_STORY: PlayScreen = theOldRoadOn(
            Page.of(
                aWalkIntoTheFight().copy(
                    past = listOf(
                        Line(Line.Kind.Scene, "Goblins burst from the treeline."),
                        Line(Line.Kind.Event, "Corin Vale casts Fire Bolt at the Goblin Warrior and hits.", Icon.Spell, round = 1),
                        Line(Line.Kind.Event, "The Goblin Warrior strikes Ash with its scimitar.", Icon.Hit, round = 1),
                        Line(Line.Kind.Event, "Ash takes 5 slashing damage.", round = 1),
                        Line(Line.Kind.Event, "Ash swings at the Goblin Warrior and misses.", Icon.Miss, round = 2),
                        Line(Line.Kind.Event, "Wren makes a Dexterity saving throw.", Icon.Success, round = 2),
                    ),
                ),
            ),
            open = PlayScreen.Open.Journal,
        )

        /** The camp on the road, both rests shown in full for Ash and Wren. */
        val FULL_CAMP: PlayScreen = theOldRoadOn(
            Page.of(aWalkOnTheOldRoad(at = "road")).copy(
                camp = mapOf(
                    SHORT_REST to Rest(
                        "Short rest", "1 hour", Icon.ShortRest,
                        listOf("Ash, 9 of 12 HP and 2 of 3 Hit Dice (d10)", "Wren, 7 of 7 HP and 1 of 1 Hit Dice (d6)"),
                    ),
                    LONG_REST to Rest(
                        "Long rest", "wait 3 hours, then 8", Icon.LongRest,
                        listOf("Ash, back to 12 HP", "Wren, back to 7 HP and 2 of 2 spell slots"),
                    ),
                ),
            ),
            open = PlayScreen.Open.Camp,
        )

        /** Tam's stall once the dagger is bought, the trade told with Undo. */
        val A_TRADE_TOLD: PlayScreen = theOldRoadOn(Page.of(aWalkAtTamsStall("shop-after-buying")).copy(undoable = true))
            .copy(note = PlayScreen.Note.Traded("Corin Vale buys Dagger for 2 gp."))
    }
}
