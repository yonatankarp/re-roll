package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the party sees of the dark room: Dim Light on the first three squares of row 0, Darkness on rows 5 and 6, and
// the wall down column 6 but for its door on row 3. A square in Darkness is seen only by a sense that reaches it, so
// the fighter, human, sees none of it but the wall's squares that light never matters for.

/** What the fighter on 1,1 sees of the dark room. */
private val SEEN_FROM_THE_LIGHT = seenOn(
    "ooooooo-----",
    "ooooooo-----",
    "ooooooo-----",
    "oooooooooooo",
    "oooooooooooo",
    "------o-----",
    "------o-----",
)

class FogInTheDarkTest {
    @Test
    fun `the fighter sees the dim squares but none in darkness`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 1), aGoblin() to Square(1, 6), rows = THE_DARK_ROOM,
        )
        val expected = SEEN_FROM_THE_LIGHT

        // When
        val actual = fight.squaresSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in the darkness is not seen`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 1), aGoblin() to Square(1, 6), rows = THE_DARK_ROOM,
        )
        val expected = emptySet<ActorId>()

        // When
        val actual = fight.foesSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in dim light is seen`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 1), aGoblin() to Square(0, 0), rows = THE_DARK_ROOM,
        )
        val expected = setOf(GOBLIN)

        // When
        val actual = fight.foesSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter standing in darkness sees the lit room beyond it and the goblin in it`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 6), aGoblin() to Square(1, 1), rows = THE_DARK_ROOM,
        )
        val expected = setOf(GOBLIN) to seenOn(
            "ooooooo--ooo",
            "ooooooo-oooo",
            "oooooooooooo",
            "ooooooooo---",
            "ooooooo-----",
            "------o-----",
            "------o-----",
        )

        // When
        val actual = fight.foesSeen() to fight.squaresSeen()

        // Then
        assertEquals(expected, actual)
    }
}
