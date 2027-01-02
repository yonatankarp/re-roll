package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin warrior on 5,4 taking 5 Piercing beside the warlock companion on 5,5, concentrating on Hex, the player far
// off: dropping while it bears the curse of the creature whose turn it is marks that turn as one its curse's bearer
// dropped on, kept beside what the turn has used already, and gone once the warlock's next turn comes round. Nothing
// marks it when the goblin survives, bears only the curse's hindrance, bears another's curse, or drops on another's turn.

private fun theWarlockBeside(goblin: Actor, warlock: Actor = aWarlockHexing()) =
    theCompanionAmong(warlock, goblin to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 5))

private fun DndState.marksFromHitting(): List<DndEvent> =
    dealt(GOBLIN, null, mapOf(DamageType.Piercing to 5), false, HEX_RULEBOOK, noDice())
        .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.OncePerTurnUsed }

private fun aGoblinCursed(hp: Int = 3) = aGoblin(effects = listOf(hexedInRound()), hp = hp)

class MarkDroppedTest {
    @Test
    fun `the goblin bearing the warlock's curse dropping on its turn marks the turn`() {
        // Given
        val expected = listOf(DndEvent.OncePerTurnUsed(ALLY, Actor.TurnMark.MARK_DROPPED))

        // When
        val actual = theWarlockBeside(aGoblinCursed()).marksFromHitting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin surviving the hit marks nothing`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theWarlockBeside(aGoblinCursed(hp = 8)).marksFromHitting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin bearing only the curse's hindrance, no mark, marks nothing`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theWarlockBeside(aGoblin(effects = listOf(hinderedInRound(Ability.Strength)), hp = 3)).marksFromHitting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin bearing another's curse marks nothing`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theWarlockBeside(aGoblin(effects = listOf(hexedInRound().copy(caster = ALLY_2)), hp = 3)).marksFromHitting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cursed goblin dropping on another's turn marks nothing`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theWarlockBeside(aGoblinCursed()).atTurnOf(GOBLIN_2).marksFromHitting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the mark is kept beside what the turn has used already`() {
        // Given
        val slotSpent = Actor.TurnMark.of("slotSpent")
        val fight = theWarlockBeside(aGoblinCursed(), aWarlockHexing().copy(usedThisTurn = listOf(slotSpent)))
        val expected = listOf(slotSpent, Actor.TurnMark.MARK_DROPPED)

        // When
        val actual = fight.after(fight.dealt(GOBLIN, null, mapOf(DamageType.Piercing to 5), false, HEX_RULEBOOK, noDice()))
            .actors.getValue(ALLY).usedThisTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the warlock's next turn comes round its curse may move`() {
        // Given
        val dropped = theWarlockBeside(aGoblinCursed())
        var fight = dropped.after(dropped.dealt(GOBLIN, null, mapOf(DamageType.Piercing to 5), false, HEX_RULEBOOK, noDice()))
        do fight = fight.apply(DndEvent.TurnAdvanced) while (checkNotNull(fight.combat).current != ALLY)
        val expected = listOf("lasting:srd52:spell/hex|goblin-2")

        // When
        val actual = fight.offeredUnderHex("lasting:")

        // Then
        assertEquals(expected, actual)
    }
}
