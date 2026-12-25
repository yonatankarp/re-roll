package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

/** [id]'s Hit Dice spent, each a die of so many sides showing a face (Constitution +2) and what it healed, in order. */
private fun healed(id: String, vararg dice: Triple<Int, Int, Int>) = dice.flatMap { (sides, face, amount) ->
    listOf(
        Occurrence.Own(DndEvent.ResourceSpent(ActorId(id), Actor.Resource.HitDice, 1)),
        Occurrence.Own(DndEvent.DieRolled(ActorId(id), DndEvent.DieRolled.What.HitDie, sides, face, 2, face + 2)),
        Occurrence.Own(DndEvent.Healed(ActorId(id), amount)),
    )
}

/** A d10 showing [face] that healed [amount]. */
private fun d10(face: Int, amount: Int) = Triple(10, face, amount)

/** A d8 showing [face] that healed [amount]. */
private fun d8(face: Int, amount: Int) = Triple(8, face, amount)

/** The hurt fighter's Short Rest with [companions], the others spending on dice showing [faces]. */
private fun spentBy(vararg companions: Actor, faces: List<Int>): List<Occurrence<DndEvent>> {
    val run: DndState = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 3).joinedBy(*companions)
    return run.running(DndFrame.CompanionsSpend(run.restStart()), ScriptedDice(faces)).events
}

class CompanionsSpendTest {
    @Test
    fun `a companion spends its hit dice until healed, the player spending none`() {
        // Given
        val expected = healed("ally", d10(2, 4), d10(3, 5), d10(9, 11))

        // When
        val actual = spentBy(aCompanion("ally", A_LEVEL_THREE_FIGHTER, hp = 4), faces = listOf(2, 3, 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion stops spending once healed`() {
        // Given
        val expected = healed("ally", d10(9, 3))

        // When
        val actual = spentBy(aCompanion("ally", A_LEVEL_THREE_FIGHTER, hp = 25), faces = listOf(9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion spends only the hit dice it has left, from its next`() {
        // Given
        val expected = healed("ally", d8(8, 10), d8(8, 10))

        // When
        val actual = spentBy(aCompanion("ally", A_FIGHTER_TURNED_ROGUE, 4, hitDiceSpent(1)), faces = listOf(8, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion at full health spends nothing`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = spentBy(aCompanion("ally", A_LEVEL_THREE_FIGHTER, hp = 28), faces = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dead, a creature with no character and a foe spend nothing`() {
        // Given
        val dead = aCompanion("dead", A_LEVEL_THREE_FIGHTER, hp = 0).copy(deathSaves = Actor.DeathSaves(0, 3))
        val wolf = Actor(
            ActorId("wolf"), Actor.Side.Party, 2, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            build = null, heroicInspiration = false, monster = Monster.Id(GOBLIN_WARRIOR),
        )
        val foe = Actor(
            ActorId("foe"), Actor.Side.Enemy, 2, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            build = A_LEVEL_THREE_FIGHTER, heroicInspiration = false, monster = null,
        )
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = spentBy(dead, wolf, foe, faces = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `companions spend one after another, in the party's order`() {
        // Given
        val expected = healed("a1", d10(5, 7), d10(6, 8), d10(7, 9)) + healed("a2", d10(8, 10), d8(1, 3), d8(2, 4))

        // When
        val actual = spentBy(
            aCompanion("a1", A_LEVEL_THREE_FIGHTER, hp = 4),
            aCompanion("a2", A_FIGHTER_TURNED_ROGUE, hp = 4),
            faces = listOf(5, 6, 7, 8, 1, 2),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a downed companion, which a rest needs 1 hit point to start, spends no hit dice`() {
        // Given
        val downed = aCompanion("ally", A_LEVEL_THREE_FIGHTER, hp = 0).copy(deathSaves = Actor.DeathSaves(1, 0))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = spentBy(downed, faces = listOf(5, 6, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the companions have spent theirs the short rest ends`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(DndFrame.FinishRest(Rest.Short, run.restStart()))

        // When
        val actual = run.running(DndFrame.CompanionsSpend(run.restStart())).framesRun()

        // Then
        assertEquals(expected, actual)
    }
}
