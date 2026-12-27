package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.save.record.Stored
import kotlin.test.Test
import kotlin.test.assertEquals

// Ground fought on under the sky in daylight: a save keeps that it is, in the fight going on and in the event that
// began it, and ground fought on otherwise is written as it always was, with no word of sunlight.

private val SUNLIT_GROUND = THE_GROUND.withSunlight(true)

private val A_SUNLIT_FIGHT = Combat(
    THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN, THE_ROGUE), 0, 1, THE_PLACEMENT, SUNLIT_GROUND, SOMEWHERE_TO_FLEE, null, 0,
    emptyMap(), null, emptyList(),
)

private val A_FIGHT_UNDER_NO_SKY = Combat(
    THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN, THE_ROGUE), 0, 1, THE_PLACEMENT, THE_GROUND, SOMEWHERE_TO_FLEE, null, 0,
    emptyMap(), null, emptyList(),
)

class SunlitGroundSavedTest {
    @Test
    fun `a fight on sunlit ground reads back in sunlight`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR), combat = A_SUNLIT_FIGHT))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the start of a fight on sunlit ground reads back in sunlight`() {
        // Given
        val started = DndEvent.CombatStarted(
            THE_REARGUARD, listOf(THE_GOBLIN_WARRIOR), listOf(THE_GOBLIN), THE_PLACEMENT, SUNLIT_GROUND,
            SOMEWHERE_TO_FLEE, null, PartyShare.of(1.0), null,
        )
        val save = aSaveHolding(events = listOf(started))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight on ground under no sky reads back under no sky`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR), combat = A_FIGHT_UNDER_NO_SKY))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sunlit ground is written in sunlight`() {
        // Given
        val expected = Stored.Truth(true)

        // When
        val actual = SUNLIT_GROUND.stored.fields["sunlight"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ground under no sky is written with no word of sunlight`() {
        // Given
        val expected = false

        // When
        val actual = "sunlight" in THE_GROUND.stored.fields

        // Then
        assertEquals(expected, actual)
    }
}
