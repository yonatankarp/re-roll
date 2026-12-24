package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.dnd.system.GOBLIN_CHIEF
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A condition the story left the hero for the next fight, waiting on his sheet between scenes, until the roadside fight (two
// goblin warriors) starts and it takes hold or is dropped.

private fun leftWith(vararg pending: PendingCondition): DndState =
    HOLLIS_CHOSEN.after(pending.map { Occurrence.Own(DndEvent.ConditionPending(it)) })

private val FRIEND = ActorId("friend")

/** Hollis's run with a friend along, a second fighter as Hollis is. */
private fun withAFriend(): DndState {
    val hollis = HOLLIS_CHOSEN.player
    val friend = Actor(
        FRIEND, hollis.side, hollis.hp, hollis.tempHp, hollis.deathSaves, hollis.effects, hollis.exhaustion, hollis.budget,
        hollis.usedThisTurn, hollis.spent, hollis.inventory, hollis.build, hollis.heroicInspiration, hollis.monster,
    )
    return DndState(HOLLIS_CHOSEN.actors.values + friend, HOLLIS_CHOSEN.gold, HOLLIS_CHOSEN.difficulty, HOLLIS_CHOSEN.combat)
}

private val FEAR_OF_THE_WARRIORS = PendingCondition(ActorId.PLAYER, Condition.Frightened, Monster.Id(GOBLIN_WARRIOR))

class NextFightTest {
    @Test
    fun `a fear left for the next fight waits on the sheet by its mark, and is not among its words`() {
        // Given
        val expected = listOf("frightened") to emptyList<String>()

        // When
        val actual = THE_VIEW.party(leftWith(FEAR_OF_THE_WARRIORS)).first().let { it.nextFight to it.tags }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it no longer waits once the fight starts and the fear takes hold, a live condition then`() {
        // Given
        val expected = emptyList<String>() to listOf("frightened")

        // When
        val actual = THE_VIEW.party(leftWith(FEAR_OF_THE_WARRIORS).fighting(ROADSIDE_FIGHT, "start-0")).first().let { it.nextFight to it.tags }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it no longer waits once the fight starts without the fear's source and drops it`() {
        // Given
        val fearOfTheChief = PendingCondition(ActorId.PLAYER, Condition.Frightened, Monster.Id(GOBLIN_CHIEF))
        val expected = emptyList<String>() to emptyList<String>()

        // When
        val actual = THE_VIEW.party(leftWith(fearOfTheChief).fighting(ROADSIDE_FIGHT, "start-0")).first().let { it.nextFight to it.tags }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two conditions left each wait`() {
        // Given
        val expected = listOf("frightened", "poisoned")

        // When
        val actual = THE_VIEW.party(leftWith(FEAR_OF_THE_WARRIORS, PendingCondition(ActorId.PLAYER, Condition.Poisoned))).first().nextFight

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead hero's fear no longer waits once the fight starts`() {
        // Given
        val dead = HOLLIS_CHOSEN.withHollis(hp = 0, failures = 3).after(listOf(Occurrence.Own(DndEvent.ConditionPending(FEAR_OF_THE_WARRIORS))))
        val expected = emptyList<String>()

        // When
        val actual = THE_VIEW.party(dead.fighting(ROADSIDE_FIGHT, "start-0")).first().nextFight

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear left on a friend waits on the friend's sheet, not on the hero's`() {
        // Given
        val withAFriend = withAFriend().after(listOf(Occurrence.Own(DndEvent.ConditionPending(PendingCondition(FRIEND, Condition.Frightened, Monster.Id(GOBLIN_WARRIOR))))))
        val expected = listOf(emptyList(), listOf("frightened"))

        // When
        val actual = THE_VIEW.party(withAFriend).map { it.nextFight }

        // Then
        assertEquals(expected, actual)
    }
}
