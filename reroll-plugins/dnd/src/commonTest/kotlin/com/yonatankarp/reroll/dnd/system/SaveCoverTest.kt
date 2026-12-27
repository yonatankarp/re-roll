package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.state.DndEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// Cover on a saving throw: what it adds to Armor Class it adds to a Dexterity save, and to no other. A goblin warrior
// (Dexterity +2, Strength -1, Wisdom -1) saving against DC 13 on a d20 showing 10.

/** The goblin's save of [ability] behind [cover], as the log keeps it. */
private fun theGoblinSaving(ability: Ability, cover: Cover): DndEvent.RollReported? {
    val state = anArena(aGoblin() to Square(5, 5))
    return state.actors.getValue(GOBLIN).rollSave(ability, Dc.of(13), state, rulebookOf(SRD_FIGHTER), ScriptedDice(listOf(10)), cover).rolled
}

class SaveCoverTest {
    @Test
    fun `half cover adds two to a dexterity save`() {
        // Given
        val expected = aSave(GOBLIN, Ability.Dexterity, 13, 10, 14)

        // When
        val actual = theGoblinSaving(Ability.Dexterity, Cover.Half)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three quarters cover adds five to a dexterity save`() {
        // Given
        val expected = aSave(GOBLIN, Ability.Dexterity, 13, 10, 17)

        // When
        val actual = theGoblinSaving(Ability.Dexterity, Cover.ThreeQuarters)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half cover adds nothing to a wisdom save`() {
        // Given
        val expected = aSave(GOBLIN, Ability.Wisdom, 13, 10, 9)

        // When
        val actual = theGoblinSaving(Ability.Wisdom, Cover.Half)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three quarters cover adds nothing to a strength save`() {
        // Given
        val expected = aSave(GOBLIN, Ability.Strength, 13, 10, 9)

        // When
        val actual = theGoblinSaving(Ability.Strength, Cover.ThreeQuarters)

        // Then
        assertEquals(expected, actual)
    }
}
