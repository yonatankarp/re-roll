package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The note on a turn's spell groups: the slots left at the lowest level the group's spells can be cast with. Corin
// Vale at the roadside at his first and third levels.

private val MAGIC_MISSILE = TurnChoice.Cast(spellId("magic-missile"), TurnChoice.Cast.Aim.LowestHitPoints)
private val FIRE_BOLT = TurnChoice.Use(KnownAction.Id.Cast(spellId("fire-bolt")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
private val THROWN_DAGGER = TurnChoice.Use(KnownAction.Id.Thrown(srdItem("dagger")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
private val ACID_ARROW = TurnChoice.Use(KnownAction.Id.Cast(spellId("acid-arrow")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)

/** [this] run with [count] of the player's spell slots of [level] spent. */
private fun DndState.spending(level: Int, count: Int): DndState =
    after(listOf(Occurrence.Own(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.SpellSlot(level), count))))

/** Each group's heading and its note, in the order drawn, of a turn offering [choices] in [state]. */
private fun notes(state: DndState, vararg choices: TurnChoice): List<Pair<String?, String?>> =
    drawn(*choices, state = state).map { it.title to it.note }

class SpellGroupNoteTest {
    @Test
    fun `a level 1 spell group notes the level 1 slots left and a cantrip group notes nothing`() {
        // Given
        val expected = listOf("Cantrips" to null, "Level 1 spells" to "2 slots")

        // When
        val actual = notes(corinAtTheRoadside(), FIRE_BOLT, MAGIC_MISSILE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one slot left is noted as one`() {
        // Given
        val expected = listOf("Level 1 spells" to "1 slot")

        // When
        val actual = notes(corinAtTheRoadside().spending(level = 1, count = 1), MAGIC_MISSILE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no level 1 slot left the group notes the level 2 slots it would spend`() {
        // Given
        val expected = listOf("Level 1 spells" to "1 slot")

        // When
        val actual = notes(corinAtTheRoadside(level = 3).spending(level = 1, count = 4).spending(level = 2, count = 1), MAGIC_MISSILE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 2 spell group notes the level 2 slots left, not the level 1 slots`() {
        // Given
        val expected = listOf("Level 1 spells" to "4 slots", "Level 2 spells" to "2 slots")

        // When
        val actual = notes(corinAtTheRoadside(level = 3), MAGIC_MISSILE, ACID_ARROW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack group notes nothing`() {
        // Given
        val expected = listOf("Attacks" to null)

        // When
        val actual = notes(corinAtTheRoadside(), THROWN_DAGGER)

        // Then
        assertEquals(expected, actual)
    }
}
