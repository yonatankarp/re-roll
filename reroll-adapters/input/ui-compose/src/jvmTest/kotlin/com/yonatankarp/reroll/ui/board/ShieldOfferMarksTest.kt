package com.yonatankarp.reroll.ui.board

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theChiefsHitOn
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theWizardChosenOnTheChiefsTurn
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin chief's attack on the road hitting the wizard Corin Vale while the player is asked whether to cast Shield:
// the chief's token read out as attacking and Corin's as being hit, the board drawn with the marks, and once the offer is
// answered neither read out so nor drawn; the wizard ringed as a target chosen is, and the attack drawn beside the ring;
// and the marks kept while the cues of the answer before the offer play.
@OptIn(ExperimentalTestApi::class)
class ShieldOfferMarksTest {
    @Test
    fun `while shield is asked the wizard's token is read out as being hit`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(ActorId.PLAYER))))) }
        val expected = "$WIZARD, $BEING_HIT"

        // When
        val actual = theTokenOf(WIZARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shield is asked the chief's token is read out as attacking`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(ActorId.PLAYER))))) }
        val expected = "$CHIEF, $ATTACKING"

        // When
        val actual = theTokenOf(CHIEF)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the offer is answered the wizard's token says nothing of a hit`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(null))))) }
        val expected = WIZARD

        // When
        val actual = theTokenOf(WIZARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the board is drawn with the marks while shield is asked and without them once it is answered`() = inADesktopWindow {
        // Given
        var hit by mutableStateOf<ActorId?>(ActorId.PLAYER)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(hit))))) }
        val expected = true

        // When
        val asked = theBoardDrawn()
        hit = null
        val answered = theBoardDrawn()
        val actual = asked != answered

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shield is asked the wizard's token is ringed as a target chosen is`() = inADesktopWindow {
        // Given
        val struck = theChiefsHitOn(ActorId.PLAYER).fighters.single { it.id == ActorId.PLAYER }
        val chosen = theWizardChosenOnTheChiefsTurn().fighters.single { it.id == ActorId.PLAYER }
        var hit by mutableStateOf(true)
        setContent { BookTheme(still = true) { Token(if (hit) struck else chosen, null, TOKEN, Modifier.testTag(TAG)) } }
        val expected = true

        // When
        val ringedHit = theTokenDrawn()
        hit = false
        val ringedChosen = theTokenDrawn()
        val actual = ringedHit == ringedChosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shield is asked the board shows more than the wizard's ring, the chief's attack`() = inADesktopWindow {
        // Given
        var hit by mutableStateOf(true)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = if (hit) theChiefsHitOn(ActorId.PLAYER) else theWizardChosenOnTheChiefsTurn())))) }
        val expected = true

        // When
        val struck = theBoardDrawn()
        hit = false
        val chosen = theBoardDrawn()
        val actual = struck != chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the attack's cues play before shield is asked, the marks stand as the offer has them`() {
        // Given
        val asked = theChiefsHitOn(ActorId.PLAYER)
        val cues = RecordedView.of("combat-round-two").cues
        val expected = asked.fighters.map { it.strike }

        // When
        val actual = standing(theChiefsHitOn(null), asked, cues, NONE_PLAYED).map { it.strike }

        // Then
        assertEquals(expected, actual)
    }

    /** Every pixel of the token drawn alone as it is drawn now, in order. */
    private fun ComposeUiTest.theTokenDrawn(): List<Int> {
        waitForIdle()
        return onNodeWithTag(TAG).captureToImage().toPixelMap().buffer.toList()
    }

    /** What the token on the board of the fighter named [name] is read out as. */
    private fun ComposeUiTest.theTokenOf(name: String): String =
        // A token on the board, not its place in the turn order, says whether it is picked.
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and hasContentDescription(name, substring = true)).fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].single()

    /** Every pixel of the board as it is drawn now, in order. */
    private fun ComposeUiTest.theBoardDrawn(): List<Int> {
        waitForIdle()
        return onNodeWithTag(BOARD).captureToImage().toPixelMap().buffer.toList()
    }

    private companion object {
        const val WIZARD = "Corin Vale"
        const val CHIEF = "Goblin Chief"
        const val TAG = "token"
        val TOKEN = 64.dp
    }
}
