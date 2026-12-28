package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that hinders its target (srd52 ettin, worg, fire giant, adult black dragon; HitEffectFixture):
// Disadvantage on its next attack roll until the end of its next turn, Advantage on the next attack roll against it until
// the start of the attacker's next turn, or acid at the end of its next turn, each from the action that hit, in the order
// printed. The attacker on 5,4, its turn; the creature it hits beside it on 5,5, next in the order.

private val ATTACKER = ActorId("attacker")
private val PLAYER = ActorId.PLAYER

/** A fight in which the stat block [attacker] stands beside the player on its turn. */
private fun besideThePlayer(attacker: ContentId): DndState =
    anArena(fighter(ATTACKER, Actor.Side.Enemy, hp = 40, statBlock = attacker) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))

/** What the attacker's first action leaves on the player once it hits. */
private fun DndState.hitLeaves(): List<DndEvent> =
    leftOnAHit(actors.getValue(ATTACKER), KnownAction.Id.Printed(0), PLAYER, emptyList(), ARENA_RULEBOOK).mapNotNull { (it as? Occurrence.Own)?.event }

/** [modifier] from the attacker's first action on the player, lasting as [lasts] says and running out as [runsOut] says. */
private fun fromTheHit(modifier: Modifier, lasts: ActiveEffect.Lasts, runsOut: ActiveEffect.RunsOut? = null) =
    DndEvent.EffectAdded(PLAYER, ActiveEffect(ActiveEffect.Source.ofPrinted(0), ATTACKER, ActiveEffect.What.Changes(modifier), lasts, runsOut))

/** Disadvantage on the player's next attack roll until the end of its turn in the first round, from the attacker. */
private val HAMPERED_UNTIL_ITS_TURN_ENDS =
    fromTheHit(Modifier.DisadvantageOnItsNextAttack, ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(PLAYER, 1, atItsTurnEnd = true))

class HinderedOnAHitTest {
    @Test
    fun `an ettin's morningstar gives its target's next attack roll disadvantage until the end of its next turn`() {
        // Given
        val expected = listOf(HAMPERED_UNTIL_ITS_TURN_ENDS)

        // When
        val actual = besideThePlayer(SRD_ETTIN).hitLeaves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a worg's bite opens its target to the next attack until the start of the worg's next turn`() {
        // Given
        val expected = listOf(fromTheHit(Modifier.OpenToTheNextAttack, ActiveEffect.Lasts.UntilCastersNextTurn))

        // When
        val actual = besideThePlayer(SRD_WORG).hitLeaves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fire giant's hammer throw pushes its target 15 feet away and then hampers its next attack`() {
        // Given
        val expected = listOf(
            DndEvent.Moved(PLAYER, Square(5, 8), 0, listOf(Square(5, 5), Square(5, 6), Square(5, 7), Square(5, 8))),
            HAMPERED_UNTIL_ITS_TURN_ENDS,
        )

        // When
        val actual = besideThePlayer(SRD_FIRE_GIANT).hitLeaves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adult black dragon's acid arrow burns its target with 3d4 acid at the end of its next turn`() {
        // Given
        val expected = listOf(
            fromTheHit(Modifier.DamageAtTurnEnd(DiceExpression.of("3d4"), DamageType.Acid), ActiveEffect.Lasts.UntilCastersNextTurnEnds),
        )

        // When
        val actual = besideThePlayer(SRD_ADULT_BLACK_DRAGON).hitLeaves()

        // Then
        assertEquals(expected, actual)
    }
}
