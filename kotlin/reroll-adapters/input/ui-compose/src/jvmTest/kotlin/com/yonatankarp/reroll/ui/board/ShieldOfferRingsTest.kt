package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theChiefsHitOn
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin chief's attack on the road hitting the wizard Corin Vale while the player is asked whether to cast Shield:
// the wizard's token ringed, on the board and in the turn order, and the chief's, which makes the attack, and Oren's,
// who stands by, ringed in neither; once the offer is answered, no token ringed.
@OptIn(ExperimentalTestApi::class)
class ShieldOfferRingsTest {
    @Test
    fun `while shield is asked the wizard's token on the board is ringed`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(ActorId.PLAYER))))) }
        val expected = true

        // When
        val actual = ringedOnTheBoard(WIZARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shield is asked the chief's token on the board is not ringed`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(ActorId.PLAYER))))) }
        val expected = false

        // When
        val actual = ringedOnTheBoard(CHIEF)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shield is asked the wizard's token in the turn order is ringed`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(ActorId.PLAYER))))) }
        val expected = true

        // When
        val actual = ringedInTheTurnOrder(WIZARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shield is asked the chief's token in the turn order is not ringed`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(ActorId.PLAYER))))) }
        val expected = false

        // When
        val actual = ringedInTheTurnOrder(CHIEF)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shield is asked oren's token on the board is not ringed`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(ActorId.PLAYER))))) }
        val expected = false

        // When
        val actual = ringedOnTheBoard(BYSTANDER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once shield is answered no token is ringed`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = theChiefsHitOn(null))))) }
        val expected = emptyList<String>()

        // When
        val actual = onAllNodes(SemanticsMatcher.keyIsDefined(Ringed), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { it.config[Ringed] }
            .map { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString() }

        // Then
        assertEquals(expected, actual)
    }

    /** Whether the token on the board of the fighter named [name] is drawn ringed. */
    private fun ComposeUiTest.ringedOnTheBoard(name: String): Boolean =
        // A token on the board, not its place in the turn order, says whether it is picked.
        ringed(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and hasContentDescription(name, substring = true))

    /** Whether the token in the turn order of the fighter named [name] is drawn ringed. */
    private fun ComposeUiTest.ringedInTheTurnOrder(name: String): Boolean =
        ringed(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected) and hasContentDescription(name, substring = true))

    /** Whether the one token [token] matches is drawn ringed. */
    private fun ComposeUiTest.ringed(token: SemanticsMatcher): Boolean =
        onNode(SemanticsMatcher.keyIsDefined(Ringed) and token, useUnmergedTree = true).fetchSemanticsNode().config[Ringed]

    private companion object {
        const val WIZARD = "Corin Vale"
        const val CHIEF = "Goblin Chief"
        const val BYSTANDER = "Oren"
    }
}
