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
 * 860: the party surprised, the fight lost, Tobin healed, Tobin and Oren rising again, the chief's attack lost, Bram casting, a legendary action standing in on the chief, and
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

    @Test
    fun `the chiefs attack lost on a desktop`() = inADesktopWindow { played("cue-attack-lost-desktop", THE_CHIEFS_ATTACK_LOST, INTO_A_LOST_ATTACK, WidthClass.Desktop) }

    @Test
    fun `the chiefs attack lost on a phone`() = onAPhone { played("cue-attack-lost-phone", THE_CHIEFS_ATTACK_LOST, INTO_A_LOST_ATTACK, WidthClass.Phone) }

    @Test
    fun `tobin rising again on a desktop`() = inADesktopWindow { played("cue-rises-desktop", TOBIN_ROSE, INTO_A_RISING, WidthClass.Desktop) }

    @Test
    fun `oren rising again on a phone`() = onAPhone { played("cue-rises-phone", OREN_ROSE, INTO_A_RISING, WidthClass.Phone) }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val TOBIN = ActorId("companion-1")
        val BRAM = ActorId("companion-2")
        val THE_CHIEFS_ATTACK_LOST = Cue.Lost(THE_CHIEF, "Goblin Chief's attack with Scimitar is lost: Tobin is down.")
        val TOBIN_ROSE = Cue.Rose(TOBIN, "Tobin is revived.", 0.1f)

        // Oren stands in the phone's view of the board, where Tobin is at its lower edge under the caption.
        val OREN_ROSE = Cue.Rose(ActorId("companion-3"), "Oren is revived.", 0.1f)

        /** Halfway into a lost attack's 900ms. */
        const val INTO_A_LOST_ATTACK = 450L

        /** A third of the way into a rising's 650ms, its glow still bright. */
        const val INTO_A_RISING = 200L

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
