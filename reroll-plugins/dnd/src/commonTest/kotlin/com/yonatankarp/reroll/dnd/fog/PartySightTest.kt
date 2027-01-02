package com.yonatankarp.reroll.dnd.fog

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.GOBLIN_2
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.aFoggedFight
import com.yonatankarp.reroll.dnd.system.aGoblin
import com.yonatankarp.reroll.dnd.system.anAlly
import com.yonatankarp.reroll.dnd.system.foesSeen
import com.yonatankarp.reroll.dnd.system.hiding
import com.yonatankarp.reroll.dnd.system.outlinedBy
import com.yonatankarp.reroll.dnd.system.seenOn
import com.yonatankarp.reroll.dnd.system.squaresSeen
import com.yonatankarp.reroll.dnd.system.thePlayer
import com.yonatankarp.reroll.dnd.system.withoutSquare
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the party sees in the room: every square in line of sight of a party member standing on the map, and each foe
// on the map it sees. A wall down column 6 but for its door on row 3; the fighter on 1,0 unless a test moves it.

private val PLAYER = ActorId.PLAYER

/** What the fighter on 1,0 sees of the room: its own half, and through the door. */
private val SEEN_FROM_THE_CORNER = seenOn(
    "ooooooo-----",
    "ooooooo-----",
    "ooooooo-----",
    "ooooooooo---",
    "oooooooooooo",
    "ooooooo-oooo",
    "ooooooo--ooo",
)

/** What the fighter on 2,3, in line with the door, sees of the room. */
private val SEEN_THROUGH_THE_DOOR = seenOn(
    "ooooooo-----",
    "ooooooo---oo",
    "oooooooooooo",
    "oooooooooooo",
    "oooooooooooo",
    "ooooooo---oo",
    "ooooooo-----",
)

class PartySightTest {
    @Test
    fun `the fighter in the corner sees its half of the room and through the door`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1))
        val expected = SEEN_FROM_THE_CORNER

        // When
        val actual = fight.squaresSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind the wall is not seen`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1))
        val expected = emptySet<ActorId>()

        // When
        val actual = fight.foesSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin seen through the door is seen`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(2, 3), aGoblin() to Square(9, 3))
        val expected = setOf(GOBLIN) to SEEN_THROUGH_THE_DOOR

        // When
        val actual = fight.foesSeen() to fight.squaresSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally past the door sees the whole room, and the goblin behind the wall`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 0), anAlly() to Square(7, 3), aGoblin() to Square(9, 1),
        )
        val expected = setOf(GOBLIN) to (0..6).flatMap { y -> (0..11).map { x -> Square(x, y) } }.toSet()

        // When
        val actual = fight.foesSeen() to fight.squaresSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally down past the door sees nothing`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 0), anAlly(hp = 0) to Square(7, 3), aGoblin() to Square(9, 1),
        )
        val expected = emptySet<ActorId>() to SEEN_FROM_THE_CORNER

        // When
        val actual = fight.foesSeen() to fight.squaresSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that hid where the party sees its square is not seen`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(2, 3), aGoblin(effects = hiding(GOBLIN)) to Square(9, 3),
        )
        val expected = emptySet<ActorId>() to SEEN_THROUGH_THE_DOOR

        // When
        val actual = fight.foesSeen() to fight.squaresSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that hid but is outlined is seen`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(2, 3), aGoblin(effects = hiding(GOBLIN) + outlinedBy()) to Square(9, 3),
        )
        val expected = setOf(GOBLIN)

        // When
        val actual = fight.foesSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no square is not seen`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(2, 3), aGoblin() to Square(9, 3)).withoutSquare(GOBLIN)
        val expected = emptySet<ActorId>()

        // When
        val actual = fight.foesSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two goblins only the one on this side of the wall is seen`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1), aGoblin(GOBLIN_2) to Square(3, 1),
        )
        val expected = setOf(GOBLIN_2)

        // When
        val actual = fight.foesSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin down in sight is still seen`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin(hp = 0) to Square(3, 1))
        val expected = setOf(GOBLIN)

        // When
        val actual = fight.foesSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beyond the wall along the room's top edge is not seen down the edge`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 0))
        val expected = emptySet<ActorId>() to SEEN_FROM_THE_CORNER

        // When
        val actual = fight.foesSeen() to fight.squaresSeen()

        // Then
        assertEquals(expected, actual)
    }
}
