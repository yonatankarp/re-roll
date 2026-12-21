package com.yonatankarp.reroll.dnd.sight

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.SIGHT_RULEBOOK
import com.yonatankarp.reroll.dnd.system.aBlindsightGoblin
import com.yonatankarp.reroll.dnd.system.aDarkenedArena
import com.yonatankarp.reroll.dnd.system.aDarkvisionGoblin
import com.yonatankarp.reroll.dnd.system.aTruesightGoblin
import com.yonatankarp.reroll.dnd.system.theDragonbornFighter
import com.yonatankarp.reroll.dnd.system.theFighterWho
import com.yonatankarp.reroll.dnd.system.withoutSquare
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a creature sees of a square in a fight on darkened ground: Bright Light, but Dim Light down column 10 (rows 0
// to 14) and Darkness on every row from 15 down.

private val PLAYER = ActorId.PLAYER

/** Whether [viewer], standing on [at] alone in the dark arena, sees each of [squares]. */
private fun seenBy(viewer: Actor, at: Square, vararg squares: Square?): List<Boolean> {
    val fight = aDarkenedArena(viewer to at)
    return squares.map { fight.sees(fight.actors.getValue(viewer.id), it, SIGHT_RULEBOOK) }
}

class SeeingTest {
    @Test
    fun `out of a fight every square is in bright light`() {
        // Given
        val expected = Light.Bright

        // When
        val actual = DndState(listOf(theFighterWho())).lightAt(Square(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no square at all is in bright light, even on darkened ground`() {
        // Given
        val expected = Light.Bright

        // When
        val actual = aDarkenedArena(theFighterWho() to Square(5, 20)).lightAt(null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter sees a square in dim light and none in darkness, however near`() {
        // Given
        val expected = listOf(true, true, false, false)

        // When
        val actual = seenBy(theFighterWho(), Square(5, 5), Square(5, 10), Square(10, 5), Square(5, 15), Square(5, 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter standing in darkness sees the lit squares beyond it, not its own`() {
        // Given
        val expected = listOf(true, true, false)

        // When
        val actual = seenBy(theFighterWho(), Square(5, 20), Square(5, 10), Square(10, 5), Square(5, 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded fighter still sees by the light, being blinded asked apart`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = seenBy(theFighterWho(Condition.Blinded), Square(5, 5), Square(5, 10), Square(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a darkvision goblin sees into darkness 60 feet and no farther`() {
        // Given
        val expected = listOf(true, true, false)

        // When
        val actual = seenBy(aDarkvisionGoblin(), Square(5, 5), Square(5, 15), Square(5, 17), Square(5, 18))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dragonborn fighter sees into darkness 60 feet and no farther`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = seenBy(theDragonbornFighter(), Square(5, 5), Square(5, 17), Square(5, 18))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blindsight goblin sees into darkness 10 feet and no farther`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = seenBy(aBlindsightGoblin(), Square(5, 13), Square(5, 15), Square(5, 16))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a truesight goblin sees into darkness 30 feet and no farther, straight or slanting`() {
        // Given
        val expected = listOf(true, false, true, false)

        // When
        val actual = seenBy(
            aTruesightGoblin(), Square(5, 13), Square(5, 19), Square(5, 20), Square(11, 15), Square(12, 15),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with no square sees no square in darkness`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5)).withoutSquare(PLAYER)
        val expected = listOf(false, true)

        // When
        val actual = listOf(Square(5, 15), Square(10, 5)).map {
            fight.sees(fight.actors.getValue(PLAYER), it, SIGHT_RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a darkvision goblin with no square sees into darkness however far, standing nowhere`() {
        // Given
        val fight = aDarkenedArena(aDarkvisionGoblin() to Square(5, 5)).withoutSquare(GOBLIN)
        val expected = listOf(true, true)

        // When
        val actual = listOf(Square(5, 15), Square(5, 29)).map {
            fight.sees(fight.actors.getValue(GOBLIN), it, SIGHT_RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whatever has no square is seen, being in bright light`() {
        // Given
        val expected = listOf(true)

        // When
        val actual = seenBy(theFighterWho(), Square(5, 20), null)

        // Then
        assertEquals(expected, actual)
    }
}
