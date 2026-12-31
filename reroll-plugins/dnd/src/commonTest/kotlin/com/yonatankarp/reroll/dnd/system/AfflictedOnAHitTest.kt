package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that gives a condition until a moment of the fight (srd52 ettercap, merrow, giant vulture, storm
// giant; HitEffectFixture): until the start or the end of the attacker's next turn, or the end of the target's own,
// from the action that hit, each in the order printed, never on a creature immune to it, and given again where the
// target has it already. The attacker on 5,4, its turn; the creature it hits beside it on 5,5, next in the order.

private val ATTACKER = ActorId("attacker")
private val PLAYER = ActorId.PLAYER

/** A fight in which the stat block [attacker] stands beside [target] on its turn. */
private fun besides(attacker: ContentId, target: Actor): DndState =
    anArena(fighter(ATTACKER, Actor.Side.Enemy, hp = 40, statBlock = attacker) to Square(5, 4), target to Square(5, 5))

/** What the attacker's first action leaves on [target] once it hits. */
private fun DndState.hitLeaves(target: ActorId): List<DndEvent> =
    leftOnAHit(actors.getValue(ATTACKER), KnownAction.Id.Printed(0), target, emptyList(), ARENA_RULEBOOK).mapNotNull { (it as? Occurrence.Own)?.event }

/** [condition] from the attacker's first action, lasting as [lasts] says and running out as [runsOut] says. */
private fun fromTheHit(condition: Condition, lasts: ActiveEffect.Lasts, runsOut: ActiveEffect.RunsOut? = null) =
    DndEvent.EffectAdded(PLAYER, ActiveEffect(ActiveEffect.Source.ofPrinted(0), ATTACKER, ActiveEffect.What.Has(condition), lasts, runsOut))

class AfflictedOnAHitTest {
    @Test
    fun `an ettercap's bite poisons until the start of the ettercap's next turn`() {
        // Given
        val expected = listOf(fromTheHit(Condition.Poisoned, ActiveEffect.Lasts.UntilCastersNextTurn))

        // When
        val actual = besides(SRD_ETTERCAP, thePlayer(SRD_FIGHTER)).hitLeaves(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a merrow's bite poisons until the end of the merrow's next turn`() {
        // Given
        val expected = listOf(fromTheHit(Condition.Poisoned, ActiveEffect.Lasts.UntilCastersNextTurnEnds))

        // When
        val actual = besides(SRD_MERROW, thePlayer(SRD_FIGHTER)).hitLeaves(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a giant vulture's gouge poisons until the end of its target's next turn`() {
        // Given
        val expected = listOf(fromTheHit(Condition.Poisoned, ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(PLAYER, 1, atItsTurnEnd = true)))

        // When
        val actual = besides(SRD_GIANT_VULTURE, thePlayer(SRD_FIGHTER)).hitLeaves(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a storm giant's thunderbolt blinds and then deafens, in the order printed`() {
        // Given
        val expected = listOf(
            fromTheHit(Condition.Blinded, ActiveEffect.Lasts.UntilCastersNextTurn),
            fromTheHit(Condition.Deafened, ActiveEffect.Lasts.UntilCastersNextTurn),
        )

        // When
        val actual = besides(SRD_STORM_GIANT, thePlayer(SRD_FIGHTER)).hitLeaves(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature immune to the poisoned condition is not poisoned`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = besides(SRD_ETTERCAP, aGoblin(statBlock = immuneTo(Condition.Poisoned))).hitLeaves(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature poisoned already is poisoned again by the hit`() {
        // Given
        val expected = listOf(fromTheHit(Condition.Poisoned, ActiveEffect.Lasts.UntilCastersNextTurn))

        // When
        val actual = besides(SRD_ETTERCAP, thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Poisoned, by = GOBLIN)))).hitLeaves(PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
