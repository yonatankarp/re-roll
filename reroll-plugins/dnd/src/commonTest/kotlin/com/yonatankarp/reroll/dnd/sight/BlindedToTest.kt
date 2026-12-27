package com.yonatankarp.reroll.dnd.sight

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.SIGHT_RULEBOOK
import com.yonatankarp.reroll.dnd.system.aBlindsightGoblin
import com.yonatankarp.reroll.dnd.system.aDarkvisionGoblin
import com.yonatankarp.reroll.dnd.system.aGoblin
import com.yonatankarp.reroll.dnd.system.aTruesightGoblin
import com.yonatankarp.reroll.dnd.system.anArena
import com.yonatankarp.reroll.dnd.system.theFighterWho
import com.yonatankarp.reroll.dnd.system.withoutSquare
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Who can't see whom for being Blinded or for the other being Invisible: Blindsight sees past both as far as it
// reaches, and Truesight past Invisible. The viewer on 5,5 of open ground, the other where each test puts it.

private val PLAYER = ActorId.PLAYER

/** Whether [viewer] on 5,5 is blinded to [target] on [at]. */
private fun blinded(viewer: Actor, target: Actor, at: Square?): Boolean {
    val fight = anArena(viewer to Square(5, 5), target to (at ?: Square(0, 0)))
        .let { if (at == null) it.withoutSquare(target.id) else it }
    return fight.blindedTo(fight.actors.getValue(viewer.id), fight.actors.getValue(target.id), SIGHT_RULEBOOK)
}

/** Whether [target] on [at] is Invisible to [viewer] on 5,5. */
private fun unseen(target: Actor, at: Square, viewer: Actor): Boolean {
    val fight = anArena(viewer to Square(5, 5), target to at)
    return fight.unseenInvisible(fight.actors.getValue(target.id), fight.actors.getValue(viewer.id), SIGHT_RULEBOOK)
}

class BlindedToTest {
    @Test
    fun `a blinded fighter is blinded to a goblin beside it`() {
        // Given
        val expected = true

        // When
        val actual = blinded(theFighterWho(Condition.Blinded), aGoblin(), Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter not blinded is blinded to nothing`() {
        // Given
        val expected = false

        // When
        val actual = blinded(theFighterWho(), aGoblin(), Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin with blindsight is not blinded to the fighter within 10 feet`() {
        // Given
        val expected = false

        // When
        val actual = blinded(aBlindsightGoblin(GOBLIN, Condition.Blinded), theFighterWho(), Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin with blindsight is blinded to the fighter 15 feet off`() {
        // Given
        val expected = true

        // When
        val actual = blinded(aBlindsightGoblin(GOBLIN, Condition.Blinded), theFighterWho(), Square(5, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin with blindsight is not blinded to a fighter with no square`() {
        // Given
        val expected = false

        // When
        val actual = blinded(aBlindsightGoblin(GOBLIN, Condition.Blinded), theFighterWho(), null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter is unseen by a goblin warrior`() {
        // Given
        val expected = true

        // When
        val actual = unseen(theFighterWho(Condition.Invisible), Square(5, 6), aGoblin())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter is seen by a blindsight goblin within 10 feet`() {
        // Given
        val expected = false

        // When
        val actual = unseen(theFighterWho(Condition.Invisible), Square(5, 7), aBlindsightGoblin())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter is seen by a truesight goblin 30 feet off but not 35`() {
        // Given
        val expected = listOf(false, true)

        // When
        val actual = listOf(Square(5, 11), Square(5, 12)).map { unseen(theFighterWho(Condition.Invisible), it, aTruesightGoblin()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter is unseen by a darkvision goblin beside it`() {
        // Given
        val expected = true

        // When
        val actual = unseen(theFighterWho(Condition.Invisible), Square(5, 6), aDarkvisionGoblin())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter not invisible is seen by a goblin warrior`() {
        // Given
        val expected = false

        // When
        val actual = unseen(theFighterWho(), Square(5, 6), aGoblin())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter sees itself`() {
        // Given
        val fighter = theFighterWho(Condition.Invisible)
        val fight = anArena(fighter to Square(5, 5))
        val expected = false

        // When
        val actual = fight.unseenInvisible(fight.actors.getValue(PLAYER), fight.actors.getValue(PLAYER), SIGHT_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
