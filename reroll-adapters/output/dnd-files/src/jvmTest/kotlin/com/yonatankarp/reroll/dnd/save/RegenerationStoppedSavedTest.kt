package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import kotlin.test.Test
import kotlin.test.assertEquals

// The rearguard fight at the goblin's turn, the goblin burnt on it bearing the mark a troll's Regeneration is stopped
// by until its next turn (the run's content holds no troll, and a save keeps the mark whoever bears it): a save made
// before that turn keeps the mark, read back as the rules' own.

/** The goblin warrior bearing the mark of a Regeneration stopped. */
private val THE_BURNT_GOBLIN = Actor(
    THE_GOBLIN, Actor.Side.Enemy, 7, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    listOf(Actor.TurnMark.REGENERATION_STOPPED), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false,
    Monster.Id(GOBLIN_WARRIOR),
)

class RegenerationStoppedSavedTest {
    @Test
    fun `a regeneration stopped until the next turn reads back as it was`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF, THE_BURNT_GOBLIN), combat = THE_FIGHT))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the regeneration stopped is written by its name`() {
        // Given
        val expected = true

        // When
        val actual = "\"regenerationStopped\"" in dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_BURNT_GOBLIN)))).text

        // Then
        assertEquals(expected, actual)
    }
}
