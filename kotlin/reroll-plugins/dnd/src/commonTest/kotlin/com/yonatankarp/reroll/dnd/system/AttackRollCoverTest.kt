package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Cover adds to the target's Armor Class: half cover 2, three-quarters 5; a target behind Total Cover can't be
// targeted, so no attack is made at it (AttackReachTest). The fighter's shortbow (+3) from 1,2 at a goblin warrior
// (Armor Class 15) on 5,2, with the ground and the creatures between as each test draws them.

private val PLAYER = ActorId.PLAYER

private val FIELD = List(30) { ".".repeat(30) }

/** The fighter on 1,2 shooting the goblin on 5,2 over [rows], with [others] standing where given. */
private fun theShot(rows: List<String>, vararg others: Pair<Actor, Square>, faces: List<Int>) = attacked(
    anArena(thePlayer(SRD_FIGHTER) to Square(1, 2), aGoblin() to Square(5, 2), *others, terrain = terrainOf(rows)),
    PLAYER, SHORTBOW, GOBLIN, *faces.toIntArray(),
)

private fun aShotAt(armorClass: Int, natural: Int) =
    Attacked(listOf(reported(PLAYER, SHORTBOW, natural, natural + 3, GOBLIN, armorClass, A_MISS)), listOf(natural))

class AttackRollCoverTest {
    @Test
    fun `a target in the open adds nothing to its armor class`() {
        // Given
        val expected = aShotAt(armorClass = 15, natural = 10)

        // When
        val actual = theShot(FIELD, faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half cover between adds 2`() {
        // Given
        val expected = aShotAt(armorClass = 17, natural = 12)

        // When
        val actual = theShot(FIELD.marked('h', Square(3, 2)), faces = listOf(12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three-quarters cover between adds 5`() {
        // Given
        val expected = aShotAt(armorClass = 20, natural = 15)

        // When
        val actual = theShot(FIELD.marked('t', Square(3, 2)), faces = listOf(15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind total cover is not shot at, the shot lost as out of reach`() {
        // Given
        val wall = FIELD.marked('#', Square(3, 0), Square(3, 1), Square(3, 2), Square(3, 3), Square(3, 4))
        val lost = DndEvent.AttackLost(PLAYER, SHORTBOW, GOBLIN, DndEvent.AttackLost.Why.OutOfReach)
        val expected = Attacked(listOf(Occurrence.Own(lost)), emptyList())

        // When
        val actual = theShot(wall, faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin between gives half cover`() {
        // Given
        val expected = aShotAt(armorClass = 17, natural = 11)

        // When
        val actual = theShot(FIELD, aGoblin(GOBLIN_2) to Square(3, 2), faces = listOf(11))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally between gives half cover too`() {
        // Given
        val expected = aShotAt(armorClass = 17, natural = 11)

        // When
        val actual = theShot(FIELD, anAlly() to Square(3, 2), faces = listOf(11))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally between still gives half cover`() {
        // Given
        val expected = aShotAt(armorClass = 17, natural = 11)

        // When
        val actual = theShot(FIELD, anAlly(hp = 0) to Square(3, 2), faces = listOf(11))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin between gives no cover`() {
        // Given
        val expected = aShotAt(armorClass = 15, natural = 10)

        // When
        val actual = theShot(FIELD, aGoblin(GOBLIN_2, hp = 0) to Square(3, 2), faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally dead of three failures between gives no cover`() {
        // Given
        val expected = aShotAt(armorClass = 15, natural = 10)

        // When
        val actual = theShot(FIELD, anAlly(hp = 0, failures = 3) to Square(3, 2), faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin between that is not in the initiative order still gives half cover`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(1, 2), aGoblin() to Square(5, 2), terrain = terrainOf(FIELD),
        ).withOutsider(aGoblin(GOBLIN_2), Square(3, 2))
        val expected = aShotAt(armorClass = 17, natural = 11)

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin between does not lessen three-quarters cover`() {
        // Given
        val expected = aShotAt(armorClass = 20, natural = 14)

        // When
        val actual = theShot(FIELD.marked('t', Square(2, 2)), aGoblin(GOBLIN_2) to Square(3, 2), faces = listOf(14))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target beside the attacker has no cover from the ground around them`() {
        // Given
        val around = FIELD.marked('h', Square(4, 4), Square(6, 4), Square(4, 5), Square(6, 5))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4), terrain = terrainOf(around))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target diagonally beside the attacker past the corners of two walls has no cover`() {
        // Given
        val corners = FIELD.marked('#', Square(5, 4), Square(6, 5))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(6, 4), terrain = terrainOf(corners))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }
}
