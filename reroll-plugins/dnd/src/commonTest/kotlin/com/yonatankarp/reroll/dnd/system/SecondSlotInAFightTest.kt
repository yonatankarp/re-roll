package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.A_HEALING_SPENDING_A_LEVEL_2_SLOT
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell that spends a second slot besides its own, as Contingency does, cast on the caster's turn in a fight: a heal
// like Cure Wounds's (2d8) that spends a second slot of level 2 or higher. The level 3 cleric pregen (four level 1 slots,
// two level 2, Wisdom +3) knows it in place of Guiding Bolt, on 5,5, its ally at 3 of 12 Hit Points on 6,5, a goblin
// warrior on 5,4.

private const val THE_HEAL_KEY = "spell:srd52:spell/healing-and-level-2-slot"

/** The cleric at [level] knowing the heal that spends a level 2 slot besides its own, having spent [spent], beside its hurt ally. */
private fun theClericBesideItsHurtAlly(spent: Actor.Spent = Actor.Spent.Nothing, level: Int = 3): DndState = anArena(
    aClericKnowing(A_HEALING_SPENDING_A_LEVEL_2_SLOT, level, spent) to Square(5, 5), anAlly(hp = 3) to Square(6, 5), aGoblin() to Square(5, 4),
)

private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action))

class SecondSlotInAFightTest {
    @Test
    fun `cast in a fight the heal spends its own level 1 slot, the turns slot and then a level 2 slot, and heals`() {
        // Given: 2d8 rolled as 2 and 3, and the cleric's Wisdom modifier of +3
        val fight = theClericBesideItsHurtAlly()
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, slotSpent(2), Occurrence.Own(DndEvent.Healed(ALLY, 8)))

        // When
        val actual = ARENA_RULES.runFrame(castingAt(A_HEALING_SPENDING_A_LEVEL_2_SLOT.id, ALLY), fight, ScriptedDice(listOf(2, 3))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 5 cleric with no level 2 slot left spends a level 3 one as the second`() {
        // Given: a level 5 cleric has four level 1 slots, three level 2 and two level 3; 2d8 rolled as 2 and 3
        val fight = theClericBesideItsHurtAlly(slotsSpent(2 to 3), level = 5)
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, slotSpent(3), Occurrence.Own(DndEvent.Healed(ALLY, 8)))

        // When
        val actual = ARENA_RULES.runFrame(castingAt(A_HEALING_SPENDING_A_LEVEL_2_SLOT.id, ALLY), fight, ScriptedDice(listOf(2, 3))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both level 2 slots left the heal is offered at either creature, with a level 1 slot or a level 2 one`() {
        // Given
        val expected = listOf("$THE_HEAL_KEY|player", "$THE_HEAL_KEY|ally", "$THE_HEAL_KEY|player|2", "$THE_HEAL_KEY|ally|2")

        // When
        val actual = theClericBesideItsHurtAlly().castingOffered(THE_HEAL_KEY).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one level 2 slot left the heal is offered with a level 1 slot only, the level 2 one kept for the second`() {
        // Given
        val expected = listOf("$THE_HEAL_KEY|player", "$THE_HEAL_KEY|ally")

        // When
        val actual = theClericBesideItsHurtAlly(slotsSpent(2 to 1)).castingOffered(THE_HEAL_KEY).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with level 1 slots left but no level 2 the heal is not offered in the fight`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = theClericBesideItsHurtAlly(slotsSpent(2 to 2)).castingOffered(THE_HEAL_KEY).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }
}
