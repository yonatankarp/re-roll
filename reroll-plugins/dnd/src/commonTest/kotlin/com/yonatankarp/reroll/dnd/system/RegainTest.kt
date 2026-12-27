package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.feature.WILD_RESURGENCE
import com.yonatankarp.reroll.dnd.feature.WILD_SHAPE
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Getting back a spell slot with a feature, as Wild Resurgence's: for no part of the turn, one use of Wild Shape and
// Wild Resurgence's own use give back a level 1 spell slot, offered only once one is spent. The druid as the player
// beside a goblin, with two uses of Wild Shape.

private val PLAYER = ActorId.PLAYER

private val SLOT_1 = Actor.Resource.SpellSlot(1)

private val A_DRUID = buildOf(
    levels = levels(
        characterClass("srd52:class/druid", grants = mapOf(Level.of(1) to listOf(WILD_SHAPE, WILD_RESURGENCE))),
        1,
    ),
).built()

private fun theDruidHavingSpent(vararg spent: Pair<Actor.Resource, Int>): DndState =
    aSkirmish(thePlayer(SRD_FIGHTER).copy(build = A_DRUID, hp = A_DRUID.maxHp, spent = Actor.Spent(spent.toMap())))

private val RESURGENCE = "feature:${WILD_RESURGENCE.id}:0|${PLAYER.value}"

private fun resurgenceOffered(fight: DndState) =
    checkNotNull(THE_RULES.nextDecision(fight)).options.map { it.id.value }.filter { it == RESURGENCE }

private val USING_WILD_RESURGENCE = DndFrame.TakeAction(PLAYER, TurnChoice.UseFeature(PLAYER, WILD_RESURGENCE.id, 0, "Wild Resurgence"))

class RegainTest {
    @Test
    fun `wild resurgence spends a use of wild shape and its own, and gives back a level 1 slot`() {
        // Given
        val fight = theDruidHavingSpent(SLOT_1 to 1)
        val expected = listOf(
            DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("wild-shape"), 1),
            DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("wild-resurgence"), 1),
            DndEvent.ResourceRestored(PLAYER, SLOT_1, DndEvent.ResourceRestored.Restoring.Uses(1)),
        ).map { Occurrence.Own(it) }

        // When
        val actual = fight.running(USING_WILD_RESURGENCE).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is offered once a level 1 slot is spent`() {
        // Given
        val fight = theDruidHavingSpent(SLOT_1 to 1)
        val expected = listOf(RESURGENCE)

        // When
        val actual = resurgenceOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is not offered while no level 1 slot is spent, though a higher one is`() {
        // Given
        val fight = theDruidHavingSpent(Actor.Resource.SpellSlot(2) to 1)
        val expected = emptyList<String>()

        // When
        val actual = resurgenceOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is not offered with no use of wild shape left`() {
        // Given
        val fight = theDruidHavingSpent(SLOT_1 to 1, Actor.Resource.of("wild-shape") to 2)
        val expected = emptyList<String>()

        // When
        val actual = resurgenceOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is not offered once its own use is spent`() {
        // Given
        val fight = theDruidHavingSpent(SLOT_1 to 1, Actor.Resource.of("wild-resurgence") to 1)
        val expected = emptyList<String>()

        // When
        val actual = resurgenceOffered(fight)

        // Then
        assertEquals(expected, actual)
    }
}
