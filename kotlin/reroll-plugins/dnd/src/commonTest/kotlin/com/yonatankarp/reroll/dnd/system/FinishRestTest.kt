package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER

/** Hit Dice, two first-level slots and a pool of some feature's uses spent. */
private val SPENT = Actor.Spent(
    mapOf(Actor.Resource.HitDice to 1, Actor.Resource.of("slot:1") to 2, Actor.Resource.of("test:pool") to 1),
)

private val DYING = ActorId("dying")

/**
 * The hurt, Exhausted fighter with Temporary Hit Points and much spent, an ally at 1 Hit Point, a dying one, a dead
 * one, and a goblin.
 */
private fun aWearyParty(exhaustion: Int = 2): DndState {
    val run = aRunAs(SRD_FIGHTER)
        .withPlayer { it.copy(hp = 3, tempHp = 4, exhaustion = Actor.Exhaustion.of(exhaustion), spent = SPENT) }
    return run.joinedBy(
        fighter(ALLY, hp = 1).copy(spent = hitDiceSpent(1)),
        fighter(DYING, hp = 0, successes = 2, failures = 1).copy(spent = hitDiceSpent(1)),
        fighter(ActorId("dead"), hp = 0, failures = 3).copy(spent = hitDiceSpent(1)),
        goblin(hp = 3),
    )
}

class FinishRestTest {
    @Test
    fun `a short rest gives nothing back to those who began it and its hour passes, the dying not among them`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.Rested(PLAYER, Rest.Short, 12, SPENT, 0, 0)),
            Occurrence.Own(DndEvent.Rested(ALLY, Rest.Short, 12, hitDiceSpent(1), 0, 0)),
            Occurrence.Own(DndEvent.RestFinished(Rest.Short, 1)),
        )

        // When
        val actual = aWearyParty().running(DndFrame.FinishRest(Rest.Short, aWearyParty().restStart())).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back hit dice and slots, a human's heroic inspiration, and eight hours pass, the dying getting none`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.Rested(PLAYER, Rest.Long, 12, Actor.Spent(mapOf(Actor.Resource.of("test:pool") to 1)), 9, 0)),
            Occurrence.Own(DndEvent.Rested(ALLY, Rest.Long, 12, Actor.Spent.Nothing, 11, 0)),
            Occurrence.Own(DndEvent.InspirationGranted(PLAYER)),
            Occurrence.Own(DndEvent.InspirationGranted(ALLY)),
            Occurrence.Own(DndEvent.RestFinished(Rest.Long, 8)),
        )

        // When
        val actual = aWearyParty().running(DndFrame.FinishRest(Rest.Long, aWearyParty().restStart())).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a long rest those who began it are whole, a level less Exhausted, and the dying, the dead and the foe as they were`() {
        // Given
        val party = aWearyParty()
        val player = party.player.copy(
            hp = 12, tempHp = 0, exhaustion = Actor.Exhaustion.of(1),
            spent = Actor.Spent(mapOf(Actor.Resource.of("test:pool") to 1)), heroicInspiration = true,
        )
        val ally = party.actors.getValue(ALLY).copy(hp = 12, spent = Actor.Spent.Nothing, heroicInspiration = true)
        val expected = listOf(player, ally) + listOf(DYING, ActorId("dead"), GOBLIN).map(party.actors::getValue)

        // When
        val actual = party.after(party.running(DndFrame.FinishRest(Rest.Long, party.restStart())).events).actors.values.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest leaves no Exhaustion at none`() {
        // Given
        val party = aWearyParty(exhaustion = 0)
        val expected = Actor.Exhaustion.of(0)

        // When
        val actual = party.after(party.running(DndFrame.FinishRest(Rest.Long, party.restStart())).events).player.exhaustion

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest starts the count of hours since it`() {
        // Given
        val party = aWearyParty()
        val expected = 8

        // When
        val actual = party.after(party.running(DndFrame.FinishRest(Rest.Long, party.restStart())).events).sinceLongRest

        // Then
        assertEquals(expected, actual)
    }
}
