package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.REARGUARD_FIGHT
import com.yonatankarp.reroll.dnd.system.REARGUARD_GOBLIN
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Aiming an area: Corin Vale casting Sleep at the roadside. Each square is named as on the map, before whom the area
// catches there by name, the squares that catch most first.

private fun aimingSleep(): List<Pair<String, String>> {
    val (playing, turn) = atThePlayersFirstTurn(aRunAs(SRD_WIZARD), ROADSIDE_FIGHT, "replay-0")
    return playing.after(turn, "spell:srd52:spell/sleep|aim").second.labels()
}

class AreaChoicesTest {
    @Test
    fun `each square names the goblins it catches, both of them, one, the other, then nobody`() {
        // Given
        val expected = listOf(
            "8,5" to "I6: catches Goblin Warrior 1 and Goblin Warrior 2",
            "9,5" to "J6: catches Goblin Warrior 1 and Goblin Warrior 2",
            "10,5" to "K6: catches Goblin Warrior 1 and Goblin Warrior 2",
            "8,3" to "I4: catches Goblin Warrior 1",
            "9,3" to "J4: catches Goblin Warrior 1",
            "10,3" to "K4: catches Goblin Warrior 1",
            "8,4" to "I5: catches Goblin Warrior 1",
            "9,4" to "J5: catches Goblin Warrior 1",
            "10,4" to "K5: catches Goblin Warrior 1",
            "8,6" to "I7: catches Goblin Warrior 2",
            "9,6" to "J7: catches Goblin Warrior 2",
            "10,6" to "K7: catches Goblin Warrior 2",
            "8,7" to "I8: catches Goblin Warrior 2",
            "9,7" to "J8: catches Goblin Warrior 2",
            "10,7" to "K8: catches Goblin Warrior 2",
            "0,0" to "A1: catches nobody",
        )

        // When
        val actual = aimingSleep().take(expected.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning back comes last`() {
        // Given
        val expected = "back" to "Choose something else"

        // When
        val actual = aimingSleep().last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square catching three goblins names the last after and`() {
        // Given: Goblin Warrior 3 from the rearguard beside the two on the road
        val rearguard = HOLLIS_CHOSEN.fighting(REARGUARD_FIGHT, "start-0").actors.getValue(REARGUARD_GOBLIN)
        val threeGoblins = DndState(THE_ROADSIDE.actors.values.toList() + rearguard)
        val aiming = AimArea(
            ActorId.PLAYER, SLEEP.id, null,
            listOf(AimArea.Aim(Square(8, 5), listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, REARGUARD_GOBLIN))),
        )
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:aim:player:1", ActorId.PLAYER, "Aim", aiming.options, aiming)
        val expected = "8,5" to "I6: catches Goblin Warrior 1, Goblin Warrior 2 and Goblin Warrior 3"

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), threeGoblins).labels().first()

        // Then
        assertEquals(expected, actual)
    }
}
