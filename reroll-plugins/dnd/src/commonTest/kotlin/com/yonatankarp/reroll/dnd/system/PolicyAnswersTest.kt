package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The answers the rules send for a creature they play picking a spell's targets or aiming its area, as the decision
// spells them: adding a goblin, casting at those picked, turning back. The wizard, played by the rules, on 5,5.

/** The wizard choosing Magic Missile's three darts with none aimed yet, offered [candidates]. */
private fun wizardAimingDarts(vararg candidates: PickTargets.Candidate, picked: List<ActorId> = emptyList()) =
    PickTargets(ActorId.PLAYER, Picking.OfSpell(MAGIC_MISSILE_ID, null), candidates.toList(), 3, true, picked)

class PolicyAnswersTest {
    @Test
    fun `a dart at the goblin answers a plus and the goblin's id`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Option.Id("+goblin")

        // When
        val actual = fight.pickPolicy(wizardAimingDarts(PickTargets.Candidate(GOBLIN, 10)), PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every dart aimed the answer is cast`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 5), aGoblin() to Square(5, 4))
        val asked = wizardAimingDarts(PickTargets.Candidate(GOBLIN, 10), picked = listOf(GOBLIN, GOBLIN, GOBLIN))
        val expected = Option.Id("cast")

        // When
        val actual = fight.pickPolicy(asked, PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no one to aim at and none aimed the answer is back`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 5))
        val expected = Option.Id("back")

        // When
        val actual = fight.pickPolicy(wizardAimingDarts(), PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no square catching a standing foe the answer to aiming is back`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aGoblin(hp = 0), other = aGoblin(GOBLIN_2, hp = 0) to Square(6, 1))
        val asked = DndFrame.AimingArea(ActorId.PLAYER, SLEEP.id, null)
        val expected = Option.Id("back")

        // When
        val actual = ARENA_RULES.policy(fight.askedBy(asked), fight, noDice())

        // Then
        assertEquals(expected, actual)
    }
}
