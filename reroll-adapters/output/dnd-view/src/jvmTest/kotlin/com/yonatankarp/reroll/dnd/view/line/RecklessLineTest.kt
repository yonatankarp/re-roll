package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.character.barbarianFromTheFighter
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Deciding to attack recklessly is told; every other mark of a turn is silent. Hollis Brand as a level 2 barbarian.

private val A_RECKLESS_HOLLIS = THE_ROADSIDE.withHollis(build = barbarianFromTheFighter(2).built())

/** The mark of having decided to attack recklessly. */
private val RECKLESS = Actor.TurnMark.of("feature:srd52:feature/reckless-attack:0")

/** The mark of the barbarian's first attack roll of its turn. */
private val FIRST_ATTACK_ROLLED = Actor.TurnMark.of("attack-rolled")

private fun marked(mark: Actor.TurnMark) = DndEvent.OncePerTurnUsed(ActorId.PLAYER, mark)

class RecklessLineTest {
    @Test
    fun `a barbarian deciding to attack recklessly is told`() {
        // Given
        val expected = "Hollis Brand attacks recklessly."

        // When
        val actual = told(marked(RECKLESS), A_RECKLESS_HOLLIS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its first attack roll of the turn leaves a mark that is not told`() {
        // Given
        val expected: String? = null

        // When
        val actual = told(marked(FIRST_ATTACK_ROLLED), A_RECKLESS_HOLLIS)

        // Then
        assertEquals(expected, actual)
    }
}
