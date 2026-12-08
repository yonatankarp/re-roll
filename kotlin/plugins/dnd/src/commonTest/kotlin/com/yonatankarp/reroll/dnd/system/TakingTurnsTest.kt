package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Turns passing in a fight: ending a turn passes it on. The rearguard on seed start-3 begins with the goblin, then the
// player, then the chief.

private val PLAYER = ActorId.PLAYER
private val PASSED = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

class TakingTurnsTest {
    @Test
    fun `ending a turn runs the end of the turn next`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin())
        val expected = listOf(Next.Run(DndFrame.EndTurn))

        // When
        val actual = THE_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.Pass), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of a turn passes the turn on`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin())
        val expected = PASSED

        // When
        val actual = THE_RULES.runFrame(DndFrame.EndTurn, fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of a turn outside a fight does nothing`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = THE_RULES.runFrame(DndFrame.EndTurn, fighter, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `everyone ending their turns goes round the order, round after round`() {
        // Given
        val fight = aRunAs(SRD_FIGHTER).fighting(REARGUARD_FIGHT, "start-3")
        val expected = listOf(
            "dnd5.5e:turn:rearguard:goblin-warrior-1:1:ab0", "dnd5.5e:turn:player:1:ab0",
            "dnd5.5e:turn:rearguard:chief-1:1:ab0", "dnd5.5e:turn:rearguard:goblin-warrior-1:2:ab0",
            "dnd5.5e:turn:player:2:ab0", "dnd5.5e:turn:rearguard:chief-1:2:ab0",
            "dnd5.5e:turn:rearguard:goblin-warrior-1:3:ab0",
        )

        // When
        var now = fight
        val actual = List(expected.size) {
            val asked = requireNotNull(THE_RULES.nextDecision(now)).id
            now = played(now, 1, noDice()).second
            asked
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each turn ended is one turn passed and nothing else`() {
        // Given
        val fight = aRunAs(SRD_FIGHTER).fighting(REARGUARD_FIGHT, "start-3")
        val expected = listOf(
            Taken(REARGUARD_GOBLIN, TurnChoice.Pass.option.id, PASSED),
            Taken(PLAYER, TurnChoice.Pass.option.id, PASSED),
            Taken(REARGUARD_CHIEF, TurnChoice.Pass.option.id, PASSED),
        )

        // When
        val actual = played(fight, 3, noDice()).first

        // Then
        assertEquals(expected, actual)
    }
}
