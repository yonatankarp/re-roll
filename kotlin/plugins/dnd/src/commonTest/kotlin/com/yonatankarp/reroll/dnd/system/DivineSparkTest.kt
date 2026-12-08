package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Divine Spark used: the action, a use of Channel Divinity, the cleric's hiding given away, then 1d8 plus its Wisdom
// modifier (+3) given back to the creature sparked, no more than it has room for (a dying one's from 0), and nothing,
// with no die, to one that can't regain Hit Points; then the fight's end is asked about and the turn goes on. The
// level 2 cleric pregen on 5,5, a fighter ally of 12 Hit Points beside it on 6,5 at the Hit Points the test names, and
// a goblin on 5,3, on d8s showing the faces given.

private val PLAYER = ActorId.PLAYER

private val DONE = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))

private val PAID = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
    Occurrence.Own(DndEvent.ResourceSpent(PLAYER, CHANNEL_DIVINITY_POOL, 1)),
)

private fun healed(target: ActorId, amount: Int) = Occurrence.Own(DndEvent.Healed(target, amount))

private fun theClericBeside(ally: Actor, cleric: Actor = theClericAt(2)) =
    anArena(cleric to Square(5, 5), ally to Square(6, 5), aGoblin() to Square(5, 3))

private fun DndState.sparked(target: ActorId, vararg faces: Int) =
    ARENA_RULES.runFrame(usingDivineSpark(target), this, ScriptedDice(faces.toList())).let { it.events to it.next }

class DivineSparkTest {
    @Test
    fun `the spark gives an ally at 3 hit points 1d8 plus 3`() {
        // Given
        val expected = PAID + healed(ALLY, 8) to DONE

        // When
        val actual = theClericBeside(anAlly(hp = 3)).sparked(ALLY, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it gives back no more than the room the ally has`() {
        // Given
        val expected = PAID + healed(ALLY, 9) to DONE

        // When
        val actual = theClericBeside(anAlly(hp = 3)).sparked(ALLY, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the cleric itself at full health it gives back nothing, the use spent all the same`() {
        // Given
        val expected = PAID + healed(PLAYER, 0) to DONE

        // When
        val actual = theClericBeside(anAlly(hp = 3)).sparked(PLAYER, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally is healed from 0`() {
        // Given
        val expected = PAID + healed(ALLY, 5) to DONE

        // When
        val actual = theClericBeside(anAlly(hp = 0, failures = 2)).sparked(ALLY, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally that can't regain hit points gets nothing and no die is rolled`() {
        // Given
        val unhealable = fighter(
            ALLY, hp = 3,
            effects = listOf(ActiveEffect(ActiveEffect.Source.of("test:x"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoHealing), ActiveEffect.Lasts.UntilEnded)),
        )
        val expected = PAID to DONE

        // When
        val actual = theClericBeside(unhealable).sparked(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden cleric gives itself away once it has paid, before the healing`() {
        // Given
        val hidden = theClericAt(2, effects = hiding(PLAYER))
        val foundOut = Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null))
        val expected = PAID + foundOut + healed(ALLY, 8) to DONE

        // When
        val actual = theClericBeside(anAlly(hp = 3), hidden).sparked(ALLY, 5)

        // Then
        assertEquals(expected, actual)
    }
}
