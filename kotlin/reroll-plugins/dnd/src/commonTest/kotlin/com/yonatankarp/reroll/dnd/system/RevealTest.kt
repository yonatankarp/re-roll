package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.ROAD_PICTURE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Every step ends by revealing the cells of the map's picture the party sees for the first time once its events land,
// and a walk reveals what the party member saw from each square of the way, not only where it stops. The room, the
// fighter on 1,0, a goblin beyond the wall.

private val PLAYER = ActorId.PLAYER
private val THE_ROAD = ROAD_PICTURE.id

/** What the fighter sees from 1,0 alone: its half of the room, and through the door. */
private val SEEN_FROM_THE_CORNER = seenOn(
    "ooooooo-----",
    "ooooooo-----",
    "ooooooo-----",
    "ooooooooo---",
    "oooooooooooo",
    "ooooooo-oooo",
    "ooooooo--ooo",
)

class RevealTest {
    @Test
    fun `walking to the door shows the room past it`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 3))
        val expected = listOf(
            theRoomSeen(
                seenOn(
                    "ooooooo-----",
                    "ooooooo--ooo",
                    "oooooooooooo",
                    "oooooooooooo",
                    "oooooooooooo",
                    "ooooooo-oooo",
                    "ooooooo---oo",
                ),
            ),
        )

        // When
        val actual = fight.revealedWalking(PLAYER, Square(3, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares seen before are not seen for the first time again`() {
        // Given
        val before = (0..6).flatMap { y -> (0..5).map { x -> Square(x, y) } }.toSet()
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 3), revealed = before)
        val expected = listOf(
            theRoomSeen(
                seenOn(
                    "------o-----",
                    "------o--ooo",
                    "------oooooo",
                    "------oooooo",
                    "------oooooo",
                    "------o-oooo",
                    "------o---oo",
                ),
            ),
        )

        // When
        val actual = fight.revealedWalking(PLAYER, Square(3, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking past the door shows what was seen through it on the way`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1))
        val expected = listOf(
            theRoomSeen(
                seenOn(
                    "ooooooo--ooo",
                    "ooooooo-oooo",
                    "oooooooooooo",
                    "oooooooooooo",
                    "oooooooooooo",
                    "ooooooo-oooo",
                    "ooooooo---oo",
                ),
            ),
        )

        // When
        val actual = fight.revealedWalking(PLAYER, Square(1, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin walking shows the party only what the party sees`() {
        // Given
        val fight = aFoggedFight(aGoblin() to Square(9, 1), thePlayer(SRD_FIGHTER) to Square(1, 0))
        val expected = listOf(theRoomSeen(SEEN_FROM_THE_CORNER))

        // When
        val actual = fight.revealedWalking(GOBLIN, Square(9, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn ending shows what the party sees, though nothing moved`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1))
        val expected = listOf(theRoomSeen(SEEN_FROM_THE_CORNER))

        // When
        val actual = THE_RULES.runFrame(DndFrame.EndTurn, fight, noDice()).events.fogs()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step that changes nothing shows nothing`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1))
        val expected = emptyList<DndEvent>()

        // When
        val actual = THE_RULES.runFrame(DndFrame.CheckCombatEnd, fight, noDice()).events.fogs()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog a step shows nothing`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1)).unfogged()
        val expected = emptyList<DndEvent>()

        // When
        val actual = THE_RULES.runFrame(DndFrame.EndTurn, fight, noDice()).events.fogs()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map cropped 2 cells right and 1 down counts its squares on the picture's cells`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 3), picture = THE_ROOM_CROPPED,
        )
        val expected = listOf(
            theRoomSeen(
                seenOn(
                    "--------------",
                    "--ooooooo-----",
                    "--ooooooo--ooo",
                    "--oooooooooooo",
                    "--oooooooooooo",
                    "--oooooooooooo",
                    "--ooooooo-oooo",
                    "--ooooooo---oo",
                ),
                THE_ROOM_CROPPED,
            ),
        )

        // When
        val actual = fight.revealedWalking(PLAYER, Square(3, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking up the road from the start shows nothing new`() {
        // Given
        val fight = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0")
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.revealedWalking(PLAYER, Square(4, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking down the road shows a corner of it not seen from the start`() {
        // Given
        val fight = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0")
        val expected = listOf(DndEvent.SquaresSeen(THE_ROAD, setOf(Square(11, 0))))

        // When
        val actual = fight.revealedWalking(PLAYER, Square(1, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking further down the road shows two cells not seen from the start`() {
        // Given
        val fight = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0")
        val expected = listOf(DndEvent.SquaresSeen(THE_ROAD, setOf(Square(10, 0), Square(11, 0))))

        // When
        val actual = fight.revealedWalking(PLAYER, Square(5, 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight after the roadside one shows only the cell of the road not seen there`() {
        // Given
        val afterTheRoadside = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0").apply(DndEvent.CombatEnded)
        val expected = listOf(DndEvent.SquaresSeen(THE_ROAD, setOf(Square(11, 0))))

        // When
        val actual = THE_RULES.startEncounter(REARGUARD_FIGHT, NO_WAY_OUT, afterTheRoadside, seeded("start-0"))
            .events.fogs()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk shows what was seen from each square of the way it went, not of the way the rules would pick`() {
        // Given: the fighter's walk to 1,6 went through the door to 8,3 and back (#416, a way the player chose), not straight
        // down its wall, from which 7,0 behind the wall is never seen
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1))
        val throughTheDoor = through("1,0 2,1 3,2 4,3 5,3 6,3 7,3 8,3 7,3 6,3 5,3 4,4 3,5 2,6 1,6")
        val expected = true to false

        // When
        val seen = { path: List<Square> ->
            THE_RULES.runFrame(DndFrame.FinishMove(PLAYER, Square(1, 6), 30, emptyList(), path), fight, noDice()).events.fogs()
                .filterIsInstance<DndEvent.SquaresSeen>().flatMap { it.cells }.toSet()
        }
        val actual = (Square(7, 0) in seen(throughTheDoor)) to (Square(7, 0) in seen(emptyList()))

        // Then
        assertEquals(expected, actual)
    }
}
