package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What Guiding Bolt's opening is worth at a goblin that deals little: the next attack's Advantage weighed by the more
// of what the goblin deals a round and what an average foe does, so a poisoned goblin is worth opening as much as any.
// A level 1 cleric companion on 5,5, a poisoned goblin warrior beside it on 5,4, another goblin on 9,1 unless the test
// says otherwise, and the cleric pregen as the player far off on 20,20.

private val PLAYER = ActorId.PLAYER

private val A_BOLT_AT_THE_GOBLIN =
    TurnChoice.Use(KnownAction.Id.Cast(GUIDING_BOLT.id), GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt), null)

/** The fight, with the second goblin unless the poisoned one is [alone]. */
private fun boltingAPoisonedGoblin(alone: Boolean = false): DndState {
    val second = if (alone) emptyArray() else arrayOf(aGoblin(GOBLIN_2) to Square(9, 1))
    return anArena(
        aCompanion(pregen = SRD_CLERIC, build = clericPregen(1).built()) to Square(5, 5),
        aGoblin(effects = listOf(given(Condition.Poisoned, by = PLAYER))) to Square(5, 4),
        *second,
        thePlayer(SRD_CLERIC) to Square(20, 20),
    )
}

class PartyBoltOpeningTest {
    @Test
    fun `at a poisoned goblin alone the opening is weighed by what that goblin deals`() {
        // Given
        val fight = boltingAPoisonedGoblin(alone = true)
        val expected = 0.4415211281250002

        // When
        val actual = fight.worthOfTheTurns(A_BOLT_AT_THE_GOBLIN)

        // Then
        assertEquals(expected, checkNotNull(actual), 1e-12)
    }

    @Test
    fun `at a poisoned goblin beside an unhurt one the opening is weighed by what an average goblin deals`() {
        // Given
        val fight = boltingAPoisonedGoblin()
        val expected = 0.39571601850920035

        // When
        val actual = fight.worthOfTheTurns(A_BOLT_AT_THE_GOBLIN)

        // Then
        assertEquals(expected, checkNotNull(actual), 1e-12)
    }
}
