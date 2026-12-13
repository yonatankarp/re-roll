package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.paper
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test

/**
 * The board of the fight on the road in its second round, as the old game recorded it from u8a, with one moment the
 * shipped fight never brings about played over it partway, as pictures at a desktop's 1280 by 800 and a phone's 400 by
 * 860: the party surprised, the fight lost, Tobin healed, Bram casting, a legendary action standing in on the chief, and
 * a lair acting with its shadow round the board. Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class BoardMomentsPicturesTest {
    private fun DesktopComposeUiTest.played(expected: String, cue: Cue, after: Long, width: WidthClass) {
        // Given
        mainClock.autoAdvance = false
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-round-two"))).copy(cues = listOf(cue)), width = width) } }

        // When
        mainClock.advanceTimeBy(after)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the party surprised as the fight begins on a desktop`() = inADesktopWindow { played("cue-surprised-desktop", Cue.Began(Cue.Surprised.Party), INTO_THE_SURPRISE, WidthClass.Desktop) }

    @Test
    fun `the party surprised as the fight begins on a phone`() = onAPhone { played("cue-surprised-phone", Cue.Began(Cue.Surprised.Party), INTO_THE_SURPRISE, WidthClass.Phone) }

    @Test
    fun `the fight lost on a desktop`() = inADesktopWindow { played("cue-defeat-desktop", Cue.Ended(Cue.Outcome.Defeat), INTO_THE_END, WidthClass.Desktop) }

    @Test
    fun `tobin healed on a desktop`() = inADesktopWindow { played("cue-healed-desktop", Cue.Healed(TOBIN, 5, "Tobin regains 5 hit points."), INTO_A_HEAL, WidthClass.Desktop) }

    @Test
    fun `bram casting on a desktop`() = inADesktopWindow { played("cue-cast-desktop", Cue.Cast(BRAM), INTO_A_SPELL, WidthClass.Desktop) }

    @Test
    fun `a legendary action taken by the chief on a desktop`() =
        inADesktopWindow { played("cue-legendary-desktop", Cue.Legendary(THE_CHIEF, "Tail Attack", "The chief lashes out."), INTO_A_LEGENDARY_ACTION, WidthClass.Desktop) }

    @Test
    fun `a lair action with its shadow on a desktop`() = inADesktopWindow { played("cue-lair-desktop", Cue.Lair("Tremor", "The ground shakes."), INTO_THE_LAIR, WidthClass.Desktop) }

    @Test
    fun `a lair action with its shadow on a phone`() = onAPhone { played("cue-lair-phone", Cue.Lair("Tremor", "The ground shakes."), INTO_THE_LAIR, WidthClass.Phone) }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val TOBIN = ActorId("companion-1")
        val BRAM = ActorId("companion-2")

        /** Into the second half of a start with a side surprised, 2200ms in all. */
        const val INTO_THE_SURPRISE = 1600L

        /** Most of the way into the end's 1300ms. */
        const val INTO_THE_END = 800L

        /** Most of the way into a heal's 650ms. */
        const val INTO_A_HEAL = 400L

        /** Most of the way into a spell's 450ms. */
        const val INTO_A_SPELL = 300L

        /** Most of the way into a legendary action's 900ms. */
        const val INTO_A_LEGENDARY_ACTION = 550L

        /** Most of the way into a lair action's 1100ms. */
        const val INTO_THE_LAIR = 700L
    }
}
