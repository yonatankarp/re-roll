package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A fight as a damaged save can hold it, at the last round or calm round a count can reach: no turn passes there, and
// the fold says so as the rules' refusal, never as a broken count.

private val PLAYER = ActorId.PLAYER

private const val ENDLESS = "A fight can't go past ${Int.MAX_VALUE} rounds"

class EndlessFightTest {
    @Test
    fun `a turn passing into a round past the last there can be is refused`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(), index = 1, round = Int.MAX_VALUE)
        val expected = ENDLESS

        // When
        val actual = assertFailsWith<Refusal> { fight.after(DndEvent.TurnAdvanced) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn passing in a fight calm for as many rounds as there can be is refused`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(), index = 1, round = 4, calmRounds = Int.MAX_VALUE)
        val expected = ENDLESS

        // When
        val actual = assertFailsWith<Refusal> { fight.after(DndEvent.TurnAdvanced) }.message

        // Then
        assertEquals(expected, actual)
    }
}
