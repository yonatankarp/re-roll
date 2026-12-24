package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.ui.fixtures.RecordedView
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
 * The fight on the road as the old game recorded it, with one of its cues played over the board partway, as pictures at
 * a desktop's 1280 by 800 and a phone's 400 by 860: the wizard's dagger and Bram's Guiding Bolt in flight, Tobin lunging at the chief with the attack told across the board,
 * the dice of his blow under the chief, Tobin's walk up beside the road drawn where the system asks for less motion,
 * and the party surprised under less motion; and Lys down and dying, from bot-6. Each is compared with its committed
 * picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class BoardMotionPicturesTest {
    private val roundTwo = RecordedView.of("combat-round-two").cues
    private val tobinsBlow = roundTwo.filterIsInstance<Cue.Rolled>().single { it.attack?.name == "Battleaxe" }
    private val theWound = roundTwo.filterIsInstance<Cue.Hurt>().single()
    private val bramsBolt = roundTwo.filterIsInstance<Cue.Rolled>().single { it.attack?.name == "Guiding Bolt" }
    private val theDagger = RecordedView.of("combat-struck").cues.filterIsInstance<Cue.Rolled>().single()
    private val tobinsWalk = RecordedView.of("combat-first-round").cues.filterIsInstance<Cue.Moved>().single()

    private fun DesktopComposeUiTest.played(expected: String, fight: String, cue: Cue?, after: Long, width: WidthClass, still: Boolean = false) {
        // Given
        mainClock.autoAdvance = false
        setContent {
            Box(Modifier.fillMaxSize().paper()) {
                aPlay(theOldRoadOn(Page.of(aWalkInTheFight(fight))).copy(cues = listOfNotNull(cue)), width = width, still = still)
            }
        }

        // When
        mainClock.advanceTimeBy(after)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the wizard's dagger flying to the chief on a desktop`() = inADesktopWindow { played("cue-missile-desktop", "combat-struck", theDagger, INTO_THE_ARROWS_FLIGHT, WidthClass.Desktop) }

    @Test
    fun `the wizard's dagger flying to the chief on a phone`() = onAPhone { played("cue-missile-phone", "combat-struck", theDagger, INTO_THE_ARROWS_FLIGHT, WidthClass.Phone) }

    @Test
    fun `bram's guiding bolt streaking to the chief on a desktop`() = inADesktopWindow { played("cue-bolt-desktop", "combat-struck", bramsBolt, INTO_THE_BOLTS_FLIGHT, WidthClass.Desktop) }

    @Test
    fun `tobin lunging at the chief on a desktop`() = inADesktopWindow { played("cue-lunge-desktop", "combat-struck", tobinsBlow, INTO_THE_LUNGE, WidthClass.Desktop) }

    @Test
    fun `tobin lunging at the chief on a phone`() = onAPhone { played("cue-lunge-phone", "combat-struck", tobinsBlow, INTO_THE_LUNGE, WidthClass.Phone) }

    @Test
    fun `the dice of tobins blow under the chief on a desktop`() = inADesktopWindow { played("cue-dice-desktop", "combat-struck", theWound, INTO_A_BLOW, WidthClass.Desktop) }

    @Test
    fun `tobins walk drawn with less motion on a desktop`() =
        inADesktopWindow { played("cue-walk-still-desktop", "combat-first-round", tobinsWalk, A_MOMENT, WidthClass.Desktop, still = true) }

    @Test
    fun `the party surprised with less motion on a desktop`() =
        inADesktopWindow { played("cue-surprised-still-desktop", "combat-round-two", Cue.Began(Cue.Surprised.Party), A_MOMENT, WidthClass.Desktop, still = true) }

    @Test
    fun `lys dying on a desktop`() = inADesktopWindow { played("fight-dying-desktop", "combat-dying", null, SETTLED, WidthClass.Desktop) }

    @Test
    fun `lys dying on a phone`() = onAPhone { played("fight-dying-phone", "combat-dying", null, SETTLED, WidthClass.Phone) }

    private companion object {
        /** At the height of the lunge, three quarters into the roll's 900ms. */
        const val INTO_THE_LUNGE = 700L

        /** Halfway through an arrow's flight, from 495ms to 795ms into the roll. */
        const val INTO_THE_ARROWS_FLIGHT = 645L

        /** Halfway through a bolt's flight, from 495ms to the roll's end at 900ms, clear of Bram and of the die. */
        const val INTO_THE_BOLTS_FLIGHT = 700L

        /** Most of the way into a blow's 650ms. */
        const val INTO_A_BLOW = 400L

        /** A moment in. */
        const val A_MOMENT = 100L

        /** Once the page has faded in. */
        const val SETTLED = 1_000L
    }
}
