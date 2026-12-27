package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the player is told when a companion thinks better or worse of a choice: only whether it approves.
class ApprovalLinesTest {
    @Test
    fun `a companion approves when its approval goes up and disapproves when it goes down`() {
        // Given
        val table = listOf(
            // moved by, the line
            1 to "Bram approves.",
            -1 to "Bram disapproves.",
        )
        val expected = table.map { (_, line) -> line }

        // When
        val actual = table.map { (by, _) -> told(DndEvent.Approved(BRAM, by), HOLLIS_AND_BRAM) }

        // Then
        assertEquals(expected, actual)
    }
}

private val BRAM = ActorId("bram")

/** Hollis Brand with a companion of the party named Bram. */
private val HOLLIS_AND_BRAM = DndState(
    listOf(
        HOLLIS_CHOSEN.player,
        Actor(
            BRAM, Actor.Side.Party, 12, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), SRD_FIGHTER.build,
            heroicInspiration = false, monster = null, name = "Bram",
        ),
    ),
)
