package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road recorded from bot-6, fought as the rest with the first attack each turn offers: the goblins'
// blows have left Lys down on 0 of her 8 hit points, dying, as the wizard is asked what to do. The chief's scimitar
// downed the wizard on the way, and Bram healed him before the answer was done.
@OptIn(ExperimentalTestApi::class)
class DyingTokenTest {
    private val dying = RecordedView.of("combat-dying")

    @Test
    fun `a fighter down and dying is read out as dying on the board and in the turn order`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-dying")))) }
        val expected = 2

        // When
        val actual = onAllNodesWithContentDescription("Lys, $DOWN, $DYING").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter dying is not dying while the cues play before the blow that downs her`() {
        // Given
        val standingBefore = Combat(
            dying.combat.title,
            dying.combat.fighters.map { with(it) { if (id != LYS) it else Combat.Fighter(id, name, side, acting, details, square, picture, health = HURT) } },
            dying.combat.board,
            dying.combat.picking,
        )
        val theBlow = dying.cues.filterIsInstance<Cue.Hurt>().single { it.fighter == LYS }
        val expected = false

        // When
        val actual = standing(standingBefore, dying.combat, dying.cues, dying.cues.indexOf(theBlow) - 1).single { it.id == LYS }.dying

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter falls dying as the blow that downs her lands`() {
        // Given
        val standingBefore = Combat(
            dying.combat.title,
            dying.combat.fighters.map { with(it) { if (id != LYS) it else Combat.Fighter(id, name, side, acting, details, square, picture, health = HURT) } },
            dying.combat.board,
            dying.combat.picking,
        )
        val theBlow = dying.cues.filterIsInstance<Cue.Hurt>().single { it.fighter == LYS }
        val expected = true

        // When
        val actual = standing(standingBefore, dying.combat, dying.cues, dying.cues.indexOf(theBlow)).single { it.id == LYS }.dying

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter downed and dying stays dying as her fall plays after the blow`() {
        // Given
        val theFall = dying.cues.filterIsInstance<Cue.Down>().single { it.fighter == LYS }
        val expected = true

        // When
        val actual = standing(lysHurt(), dying.combat, dying.cues, dying.cues.indexOf(theFall)).single { it.id == LYS }.dying

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blow that leaves a fighter standing does not show her dying though a later one downs her`() {
        // Given
        val theBlow = dying.cues.filterIsInstance<Cue.Hurt>().single { it.fighter == LYS }
        val aGrazingBlowFirst = listOf(theBlow.copy(health = HURT), theBlow)
        val expected = false

        // When
        val actual = standing(lysHurt(), dying.combat, aGrazingBlowFirst, 0).single { it.id == LYS }.dying

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard downed and then healed within the answer never shows dying`() {
        // Given
        val hisFall = dying.cues.filterIsInstance<Cue.Down>().single { it.fighter == ActorId.PLAYER }
        val expected = false

        // When
        val actual = standing(lysHurt(), dying.combat, dying.cues, dying.cues.indexOf(hisFall)).single { it.id == ActorId.PLAYER }.dying

        // Then
        assertEquals(expected, actual)
    }

    /** The fight before the answer, Lys on her feet with half her hit points. */
    private fun lysHurt() = Combat(
        dying.combat.title,
        dying.combat.fighters.map { with(it) { if (id != LYS) it else Combat.Fighter(id, name, side, acting, details, square, picture, health = HURT) } },
        dying.combat.board,
        dying.combat.picking,
    )

    private companion object {
        val LYS = ActorId("companion-3")
        const val HURT = 0.5f
    }
}
