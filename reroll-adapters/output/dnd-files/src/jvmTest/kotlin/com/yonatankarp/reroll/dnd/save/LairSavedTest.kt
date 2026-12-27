package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight in a monster's lair: a save keeps whose lair it is, in the fight going on and in the event that began it; a
// fight in no one's lair is written with no word of one. A lair naming no monster in the fight, or that is no id, is
// refused.

private const val THE_STATE = "save.log.0.events.0.state.system"

/** The lair of the save of every kind of state, as it writes it. */
private const val THE_LAIR = """"lair":"rearguard:goblin-warrior-1""""

private fun aFight(lair: ActorId?) = Combat(
    THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN, THE_ROGUE), 0, 1, THE_PLACEMENT, THE_GROUND, SOMEWHERE_TO_FLEE,
    null, 0, emptyMap(), null, emptyList(), null, FightPlan.NONE, lair = lair,
)

/** A save of every kind of state whose fight's lair is written [lair], as JSON. */
private fun aFightSavedInTheLair(lair: String) =
    SavedText(dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text.replace(THE_LAIR, """"lair":$lair"""))

class LairSavedTest {
    @Test
    fun `a fight in the goblin's lair reads back in its lair`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR), combat = aFight(THE_GOBLIN)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the start of a fight in the goblin's lair reads back in its lair`() {
        // Given
        val started = DndEvent.CombatStarted(
            THE_REARGUARD, listOf(THE_GOBLIN_WARRIOR), listOf(THE_GOBLIN), THE_PLACEMENT, THE_GROUND,
            SOMEWHERE_TO_FLEE, null, PartyShare.of(1.0), null, FightPlan.NONE, lair = THE_GOBLIN,
        )
        val save = aSaveHolding(events = listOf(started))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in no one's lair is written with no lair`() {
        // Given
        val expected = false

        // When
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR), combat = aFight(null)))
        val actual = "\"lair\"" in dndJsonSaves.write(save).text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in the lair of a member of the party is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(aFightSavedInTheLair("\"player\""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in the lair of someone not in it is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(aFightSavedInTheLair("\"nobody\""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight whose lair is no id is malformed at its lair`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.combat.lair"))

        // When
        val actual = dndJsonSaves.read(aFightSavedInTheLair("3"))

        // Then
        assertEquals(expected, actual)
    }
}
