package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Shocking Grasp's hit deals its 1d8 Lightning and then leaves the target unable to make Opportunity Attacks until its
// own next turn starts: later in this round when its turn is still to come, else in the next. The touching wizard on
// 5,5, a goblin warrior beside it on 5,4, the wizard's turn.

private val PLAYER = ActorId.PLAYER

/** The wizard's turn with the goblin beside it, the goblin's turn coming after the wizard's, or before it. */
private fun theWizardBesideTheGoblin(goblinFirst: Boolean = false, goblin: Actor = aGoblin(hp = 20)): DndState {
    val wizard = aTouchingWizard() to Square(5, 5)
    val beside = goblin to Square(5, 4)
    if (!goblinFirst) return anArena(wizard, beside)
    val fight = anArena(beside, wizard)
    return DndState(fight.actors.values.toList(), fight.gold, fight.difficulty, checkNotNull(fight.combat).at(1, 1))
}

private fun DndState.graspedWith(vararg faces: Int): List<Occurrence<DndEvent>> {
    val hit = DndFrame.ApplyHit(PLAYER, CAST_SHOCKING_GRASP, GOBLIN, critical = false, edge = Edge.None, slot = null)
    return ARENA_RULES.runFrame(hit, this, ScriptedDice(faces.toList())).events
}

/** What the wizard walking to [to] gives: what happened, and the frames to run next. */
private fun DndState.walkingTo(to: Square) = ARENA_RULES.runFrame(DndFrame.Move(PLAYER, to), this, noDice()).let { it.events to it.next }

/** What a walk to 5,7, 10 feet through [path], gives once the goblin's Opportunity Attacks, [slashing] or not, are provoked. */
private fun walkingOff(slashing: Boolean, path: List<Square>): Pair<List<Occurrence<DndEvent>>, List<Next<DndFrame, DndResume>>> {
    val provoked = if (slashing) listOf(GOBLIN to SCIMITAR) else emptyList<Pair<ActorId, KnownAction.Id>>()
    return emptyList<Occurrence<DndEvent>>() to
        provoked.map { (foe, action) -> Next.Run(DndFrame.AttackRoll(foe, action, PLAYER, opportunity = true, provokedFrom = Square(5, 5))) } +
        Next.Run(DndFrame.FinishMove(PLAYER, Square(5, 7), 10, path = path)) + Next.Run(DndFrame.CheckCombatEnd)
}

private fun aGoblinWith(effect: ActiveEffect) = aGoblin(hp = 14, effects = listOf(effect))

class ShockingGraspTest {
    @Test
    fun `its hit on a goblin whose turn comes next deals its lightning, and bars the goblin's opportunity attacks until its turn this round`() {
        // Given
        val fight = theWizardBesideTheGoblin()
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 6, false, false, DamageType.Lightning)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, shockedBy(PLAYER, GOBLIN, round = 1))),
        )

        // When
        val actual = fight.graspedWith(6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its hit on a goblin whose turn came before the wizard's bars its opportunity attacks until its turn next round`() {
        // Given
        val fight = theWizardBesideTheGoblin(goblinFirst = true)
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 6, false, false, DamageType.Lightning)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, shockedBy(PLAYER, GOBLIN, round = 2))),
        )

        // When
        val actual = fight.graspedWith(6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its hit landing on the goblin's own turn bars its opportunity attacks until its turn next round`() {
        // Given
        val fight = anArena(aGoblin(hp = 20) to Square(5, 4), aTouchingWizard() to Square(5, 5))
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 6, false, false, DamageType.Lightning)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, shockedBy(PLAYER, GOBLIN, round = 2))),
        )

        // When
        val actual = fight.graspedWith(6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard walking off a goblin its shocking grasp hit provokes nothing`() {
        // Given
        val fight = theWizardBesideTheGoblin(goblin = aGoblinWith(shockedBy(PLAYER, GOBLIN, round = 1)))
        val expected = walkingOff(slashing = false, path = through("5,5 4,6 5,7"))

        // When
        val actual = fight.walkingTo(Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard walking off a goblin its chill touch hit is slashed at`() {
        // Given
        val fight = theWizardBesideTheGoblin(goblin = aGoblinWith(chillTouchedBy(PLAYER)))
        val expected = walkingOff(slashing = true, path = through("5,5 4,6 5,7"))

        // When
        val actual = fight.walkingTo(Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }
}
