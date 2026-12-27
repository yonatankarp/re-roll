package com.yonatankarp.reroll.dnd.fog

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.THE_ROOM
import com.yonatankarp.reroll.dnd.system.aFoggedFight
import com.yonatankarp.reroll.dnd.system.aGoblin
import com.yonatankarp.reroll.dnd.system.foesSeen
import com.yonatankarp.reroll.dnd.system.thePlayer
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A wall that meets the map's edge hides what is behind it down the edge: the room, a wall down column 6 but for its
// door on row 3, for the top and bottom edges, and the room turned on its side, a wall across row 6 but for its door
// on column 3, for the left and right edges. The top edge is PartySightTest's.

/** The room turned on its side: 7 squares across, 12 down. */
private val THE_ROOM_ON_ITS_SIDE = (0 until 12).map { x -> THE_ROOM.joinToString("") { row -> row[x].toString() } }

private val THE_SIDEWAYS_PICTURE = Picture.of("test.webp", Picture.Crop(0, 0, 700, 1200), 7, 12)

private fun theGoblinsSeen(fighter: Square, goblin: Square, sideways: Boolean = false): Set<ActorId> =
    if (sideways) {
        aFoggedFight(
            thePlayer(SRD_FIGHTER) to fighter, aGoblin() to goblin,
            rows = THE_ROOM_ON_ITS_SIDE, picture = THE_SIDEWAYS_PICTURE,
        )
    } else {
        aFoggedFight(thePlayer(SRD_FIGHTER) to fighter, aGoblin() to goblin)
    }.foesSeen()

class PartySightMapEdgeTest {
    @Test
    fun `a goblin past the wall on the bottom edge is not seen down the edge`() {
        // Given
        val expected = emptySet<ActorId>()

        // When
        val actual = theGoblinsSeen(Square(1, 6), Square(9, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin past the wall on the left edge is not seen down the edge`() {
        // Given
        val expected = emptySet<ActorId>()

        // When
        val actual = theGoblinsSeen(Square(0, 1), Square(0, 9), sideways = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin past the wall on the right edge is not seen down the edge`() {
        // Given
        val expected = emptySet<ActorId>()

        // When
        val actual = theGoblinsSeen(Square(6, 1), Square(6, 9), sideways = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in a corner past the wall is not seen from the other corner of its edge`() {
        // Given
        val corners = listOf(
            Square(0, 0) to Square(11, 0), Square(11, 0) to Square(0, 0),
            Square(0, 6) to Square(11, 6), Square(11, 6) to Square(0, 6),
        )
        val expected = List(4) { emptySet<ActorId>() }

        // When
        val actual = corners.map { (fighter, goblin) -> theGoblinsSeen(fighter, goblin) }

        // Then
        assertEquals(expected, actual)
    }
}
