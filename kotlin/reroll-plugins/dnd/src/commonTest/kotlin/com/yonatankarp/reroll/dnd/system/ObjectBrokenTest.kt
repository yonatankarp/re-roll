package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// What an object's damage and destruction leave in the fight: the fighter on 5,5 behind a wall along row 3 whose only
// gap, on 5,3, a barricade fills.

private val THE_WALL = walledOn(*(0 until 30).map { Square(it, 3) }.toTypedArray())
private val THE_BARRICADE = aCrate(Square(5, 3), fills = true)

private fun behindTheBarricade() = theFighterBeside(THE_BARRICADE, terrain = THE_WALL)

class ObjectBrokenTest {
    @Test
    fun `the barricade standing keeps the fighter from walking past it`() {
        // When
        val actual = behindTheBarricade().walkTo(Square(5, 1))

        // Then
        assertNull(actual)
    }

    @Test
    fun `the barricade destroyed lets the fighter walk through where it stood`() {
        // Given
        val destroyed = DndEvent.ObjectDestroyed(THE_CRATE, setOf(Square(5, 3)))

        // When
        val actual = behindTheBarricade().after(listOf(Occurrence.Own(destroyed))).walkTo(Square(5, 1))

        // Then
        assertNotNull(actual)
    }

    @Test
    fun `damage takes the object's hit points down, never below 0`() {
        // Given
        val expected = listOf(Combat.Thing(THE_BARRICADE, 0))

        // When
        val actual = behindTheBarricade()
            .after(listOf(Occurrence.Own(DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 25)))).combat?.objects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a destroyed object is at 0 hit points whatever it had left`() {
        // Given
        val expected = listOf(Combat.Thing(THE_BARRICADE, 0))

        // When
        val actual = behindTheBarricade()
            .after(listOf(Occurrence.Own(DndEvent.ObjectDestroyed(THE_CRATE, setOf(Square(5, 3)))))).combat?.objects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object the map does not hold is not damaged`() {
        // Given
        val expected = "Only an object on the fight's map takes damage"

        // When
        val actual = assertFailsWith<Refusal> {
            behindTheBarricade().after(listOf(Occurrence.Own(DndEvent.ObjectDamaged(MapObject.Id("door"), ActorId.PLAYER, 3))))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a destroyed object opens no square it did not stand on`() {
        // Given
        val expected = "Only an object on the fight's map is destroyed, opening only the squares it filled"

        // When
        val actual = assertFailsWith<Refusal> {
            behindTheBarricade().after(listOf(Occurrence.Own(DndEvent.ObjectDestroyed(THE_CRATE, setOf(Square(6, 3))))))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a destroyed object that fills no square opens none`() {
        // Given
        val crate = aCrate(Square(5, 3), fills = false)
        val expected = "Only an object on the fight's map is destroyed, opening only the squares it filled"

        // When
        val actual = assertFailsWith<Refusal> {
            theFighterBeside(crate, terrain = THE_WALL)
                .after(listOf(Occurrence.Own(DndEvent.ObjectDestroyed(THE_CRATE, setOf(Square(5, 3))))))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight starts with every object on its map whole`() {
        // Given
        val crate = aCrate(hp = 12)
        val started = DndEvent.CombatStarted(
            A_FIGHT, emptyList(), listOf(ActorId.PLAYER), placed(30, 30, ActorId.PLAYER to Square(5, 5)),
            openGround(30, 30), NO_WAY_OUT, null, null, objects = listOf(crate),
        )
        val expected = listOf(Combat.Thing(crate, 12))

        // When
        val actual = DndState(listOf(thePlayer(SRD_FIGHTER))).apply(started).combat?.objects

        // Then
        assertEquals(expected, actual)
    }
}
