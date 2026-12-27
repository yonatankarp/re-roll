package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A Light weapon's attack marks the turn as it is made, not as it is chosen: one lost (its goblin down, no other in
// reach) opens no off-hand attack, and one made does. The rogue with a shortsword and a dagger on 5,5, a goblin beside
// it on 5,4 and another 15 feet off on 5,2, within the dagger's throw.

/** The rogue's turn once it has swung its shortsword at the goblin beside it, [hp] Hit Points left on that goblin. */
private fun afterTheSwing(hp: Int, vararg faces: Int) = anArena(
    thePlayer(SRD_ROGUE).copy(inventory = Actor.Inventory(listOf(srdItem("shortsword"), srdItem("dagger")), emptyList())) to Square(5, 5),
    aGoblin(hp = hp) to Square(5, 4),
    aGoblin(GOBLIN_2) to Square(5, 2),
).played(DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Use(SHORTSWORD, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))), *faces)
    .state

class LostLightAttackTest {
    @Test
    fun `a lost shortsword attack opens no off-hand attack`() {
        // When
        val actual = afterTheSwing(hp = 0).offeredTurn().any { it.id.value.startsWith("tactic:offhand") }

        // Then
        assertEquals(false, actual)
    }

    @Test
    fun `a shortsword attack made opens the off-hand dagger`() {
        // When: a miss (a natural 2)
        val actual = afterTheSwing(hp = 7, 2).offeredTurn().any { it.id.value.startsWith("tactic:offhand") }

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `a shortsword attack rolled again, its mark already on the turn, marks nothing more`() {
        // Given
        val fight = theRogueAfter(listOf("shortsword", "dagger"), SHORTSWORD_SWUNG)

        // When
        val actual = TACTIC_RULES.runFrame(DndFrame.AttackRoll(ActorId.PLAYER, SHORTSWORD, GOBLIN), fight, ScriptedDice(listOf(2))).events
            .count { (it as? Occurrence.Own)?.event is DndEvent.OncePerTurnUsed }

        // Then
        assertEquals(0, actual)
    }
}
