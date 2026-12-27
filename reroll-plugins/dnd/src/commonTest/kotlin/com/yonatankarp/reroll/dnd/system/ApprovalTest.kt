package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A story choice moves the approval of one of the player's living companions, the one a roll among them picks, in the
// party's order.
class ApprovalTest {
    @Test
    fun `the die picks a companion among the living ones in the party's order`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY), aCompanion(ALLY_2), aCompanion(ALLY_3))
        val table = listOf(
            // face of the d3, the companion it picks
            1 to ALLY,
            3 to ALLY_3,
        )
        val expected = table.map { (_, companion) -> listOf(Occurrence.Own(DndEvent.Approved(companion, 2))) }

        // When
        val actual = table.map { (face, _) -> THE_RULES.applyEffect(DndEffect.Approval(2), party, ScriptedDice(listOf(face))).events }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the die has a face for each living companion and no more`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY), aDyingCompanion(ALLY_2, failures = 3), aCompanion(ALLY_3))
        val expected = "A d2 can't show 3"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            THE_RULES.applyEffect(DndEffect.Approval(1), party, ScriptedDice(listOf(3)))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead companion is never picked`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).joinedBy(aDyingCompanion(ALLY, failures = 3), aCompanion(ALLY_2))
        val expected = listOf(Occurrence.Own(DndEvent.Approved(ALLY_2, -1)))

        // When
        val actual = THE_RULES.applyEffect(DndEffect.Approval(-1), party, ScriptedDice(listOf(1))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character on the other side and a creature of the party are never picked`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).joinedBy(aBandit(), aSummonedGoblin(), aCompanion(ALLY))
        val expected = listOf(Occurrence.Own(DndEvent.Approved(ALLY, 1)))

        // When
        val actual = THE_RULES.applyEffect(DndEffect.Approval(1), party, ScriptedDice(listOf(1))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no companion alive no one approves and no die is rolled`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).joinedBy(aDyingCompanion(ALLY, failures = 3))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = THE_RULES.applyEffect(DndEffect.Approval(1), party, noDice()).events

        // Then
        assertEquals(expected, actual)
    }
}

/** A character who fights against the party. */
private fun aBandit() = Actor(
    ActorId("bandit"), Actor.Side.Enemy, 7, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
    Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
    build = SRD_FIGHTER.build, heroicInspiration = false, monster = null,
)

/** A goblin warrior fighting for the party, a creature and no character. */
private fun aSummonedGoblin() = Actor(
    ActorId("summoned"), Actor.Side.Party, 7, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
    Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
    build = null, heroicInspiration = false, monster = Monster.Id(GOBLIN_WARRIOR),
)
