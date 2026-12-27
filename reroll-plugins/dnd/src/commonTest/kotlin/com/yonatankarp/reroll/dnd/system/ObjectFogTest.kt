package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Objects in the fog of war: what the party has seen of them, and what it sees once a barricade is gone.

class ObjectFogTest {
    @Test
    fun `in a room cropped from a larger picture a crate is seen by its cells on the picture, one seen being enough`() {
        // Given
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(Square(2, 2), Square(3, 2)), 10)), thePlayer(SRD_FIGHTER) to Square(2, 3),
            aGoblin() to Square(10, 3), terrain = terrainOf(THE_ROOM), picture = THE_ROOM_CROPPED, revealed = setOf(Square(4, 3)),
        )
        val expected = listOf(smashOption(WITH_THE_LONGSWORD), smashOption(WITH_THE_SHORTBOW), smashOption(BARE_HANDED))

        // When
        val actual = fight.smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barricade in the room's only door, destroyed, shows the party the squares beyond it`() {
        // Given
        val barricade = aCrate(Square(6, 3), hp = 1, fills = true)
        val leftOfTheWall = (0..5).flatMap { x -> (0..6).map { y -> Square(x, y) } }.toSet()
        val fight = anArenaWith(
            listOf(Combat.Thing(barricade, 1)), thePlayer(SRD_FIGHTER) to Square(5, 3), aGoblin() to Square(10, 6),
            terrain = terrainOf(List(7) { "......#....." }), picture = THE_ROOMS_PICTURE, revealed = leftOfTheWall,
        )
        val expected = true

        // When
        val seen = TACTIC_RULES.runFrame(
            DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CRATE)), fight, ScriptedDice(listOf(15, 5)),
        ).events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.SquaresSeen)?.cells }.flatten()
        val actual = Square(7, 3) in seen && Square(6, 3) in seen

        // Then
        assertEquals(expected, actual)
    }
}
