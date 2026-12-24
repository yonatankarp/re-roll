package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.dnd.system.GOBLIN_CHIEF
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A condition the story left the hero for the next fight, on his sheet between scenes, until the roadside fight (two
// goblin warriors) starts and it takes hold or is dropped.

private fun leftWith(vararg pending: PendingCondition): DndState =
    HOLLIS_CHOSEN.after(pending.map { Occurrence.Own(DndEvent.ConditionPending(it)) })

private val FEAR_OF_THE_WARRIORS = PendingCondition(ActorId.PLAYER, Condition.Frightened, Monster.Id(GOBLIN_WARRIOR))

class NextFightTagsTest {
    @Test
    fun `a fear left for the next fight is tagged on the sheet as waiting for it`() {
        // Given
        val expected = listOf("frightened until the next fight")

        // When
        val actual = THE_VIEW.party(leftWith(FEAR_OF_THE_WARRIORS)).first().tags

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tag is gone once the fight starts and the fear takes hold, a live condition then`() {
        // Given
        val expected = listOf("frightened")

        // When
        val actual = THE_VIEW.party(leftWith(FEAR_OF_THE_WARRIORS).fighting(ROADSIDE_FIGHT, "start-0")).first().tags

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tag is gone once the fight starts without the fear's source and drops it`() {
        // Given
        val fearOfTheChief = PendingCondition(ActorId.PLAYER, Condition.Frightened, Monster.Id(GOBLIN_CHIEF))

        // When
        val actual = THE_VIEW.party(leftWith(fearOfTheChief).fighting(ROADSIDE_FIGHT, "start-0")).first().tags

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `two conditions left are each tagged`() {
        // Given
        val expected = listOf("frightened until the next fight", "poisoned until the next fight")

        // When
        val actual = THE_VIEW.party(leftWith(FEAR_OF_THE_WARRIORS, PendingCondition(ActorId.PLAYER, Condition.Poisoned))).first().tags

        // Then
        assertEquals(expected, actual)
    }
}
