package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.PRESERVE_LIFE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Preserve Life weighed with more Bloodied in reach than it may choose: only the 20 it would heal most count. The
// level 3 Life cleric companion on 5,5 at full Hit Points, a goblin warrior on 5,4, level 1 cleric companions on 3 Hit
// Points in rows of nine from 1,6, and the cleric pregen as the player on 3 Hit Points on 6,5.

private val THE_COMPANIONS_PRESERVE_LIFE =
    TurnChoice.UseFeature(ALLY, PRESERVE_LIFE.id, 0, "Preserve Life", TurnChoice.UseFeature.Aim.Choose(20))

/** The fight with [count] bloodied companions besides the player. */
private fun bloodiedAround(count: Int): DndState {
    val bloodied = (0 until count).map { aClericCompanion(ActorId("a${it + 1}"), level = 1, hp = 3) to Square(1 + it % 9, 6 + it / 9) }
    return anArena(
        aClericCompanion() to Square(5, 5),
        aGoblin() to Square(5, 4),
        *bloodied.toTypedArray(),
        thePlayer(SRD_CLERIC, hp = 3) to Square(6, 5),
    )
}

class PartyPreserveLifeCountTest {
    @Test
    fun `with twenty bloodied in reach it is worth each of them healed by all of it`() {
        // Given
        val fight = bloodiedAround(19)
        val expected = 88.51615499999998

        // When
        val actual = fight.worthOfTheTurns(THE_COMPANIONS_PRESERVE_LIFE)

        // Then
        assertEquals(expected, checkNotNull(actual), 1e-9)
    }

    @Test
    fun `with twenty-one bloodied in reach it is worth no more, the twenty-first left out`() {
        // Given
        val fight = bloodiedAround(20)
        val expected = 88.51615499999998

        // When
        val actual = fight.worthOfTheTurns(THE_COMPANIONS_PRESERVE_LIFE)

        // Then
        assertEquals(expected, checkNotNull(actual), 1e-9)
    }
}
