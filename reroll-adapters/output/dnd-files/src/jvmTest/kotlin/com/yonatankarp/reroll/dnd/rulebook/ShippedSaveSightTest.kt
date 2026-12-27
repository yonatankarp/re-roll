package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.system.A_FIGHT
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.system.placed
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped stat block's save action asks for sight of its target only where the SRD prints it: the mummy's Dreadful
// Glare is at "one creature the mummy can see within 60 feet" (its data writes `seen: true`), the lion's Roar at "one
// creature within 15 feet" (none written). Each on its turn, first in the Initiative order, on 5,1; the player's fighter
// three squares south (15 feet), out of reach of their claws and fists.

private val MONSTER = ActorId("monster")

private fun theShipped(monster: String) = fighter(MONSTER, Actor.Side.Enemy, hp = 50, statBlock = id("srd52:monster/$monster"))

// The fighter of the party, invisible where [unseen] says.
private fun theFighter(unseen: Boolean) = fighter(ActorId.PLAYER, effects = if (unseen) listOf(INVISIBLE) else emptyList())

private val INVISIBLE = ActiveEffect(ActiveEffect.Source.of("test:effect"), ActorId.PLAYER, ActiveEffect.What.Has(Condition.Invisible), ActiveEffect.Lasts.UntilEnded)

// The fight with [monster] on 5,1, its turn, and the fighter on 5,4.
private fun facing(monster: String, unseen: Boolean): DndState {
    val standing = listOf(theShipped(monster), theFighter(unseen))
    val combat = Combat(
        A_FIGHT, standing.map { it.id }, 0, 1, placed(10, 10, MONSTER to Square(5, 1), ActorId.PLAYER to Square(5, 4)), openGround(10, 10),
        NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(), plan = FightPlan.NONE,
    )
    return DndState(standing, combat = combat)
}

// The monster's choices against the fighter, by their answers.
private fun DndState.offered(): List<String> =
    requireNotNull(SHIPPED_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

class ShippedSaveSightTest {
    @Test
    fun `the mummy glares at a fighter it sees`() {
        // Given: the Dreadful Glare is the mummy's second action
        val expected = listOf("monster:1|player")

        // When
        val actual = facing("mummy", unseen = false).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the mummy does not glare at a fighter it cannot see`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = facing("mummy", unseen = true).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the lion roars at a fighter it cannot see, as its roar needs no sight`() {
        // Given: the Roar is the lion's second action
        val expected = listOf("monster:1|player")

        // When
        val actual = facing("lion", unseen = true).offered()

        // Then
        assertEquals(expected, actual)
    }
}
