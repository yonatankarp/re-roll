package com.yonatankarp.reroll.dnd.fog

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.GOBLIN_2
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.THE_DARK_ROOM
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.aFoggedFight
import com.yonatankarp.reroll.dnd.system.aGoblin
import com.yonatankarp.reroll.dnd.system.anAlly
import com.yonatankarp.reroll.dnd.system.thePlayer
import com.yonatankarp.reroll.dnd.system.unfogged
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Whom each side knows of: in fog the party knows itself and the foes it sees; the monsters, as the DM's side, know
// everyone, and in a fight with no fog so does the party. The fighter on 1,0 of the room, a goblin behind the wall on
// 9,1 and another on 3,1 in sight.

private val PLAYER = ActorId.PLAYER

private fun theRoomWithTwoGoblins() = aFoggedFight(
    thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1), aGoblin(GOBLIN_2) to Square(3, 1),
)

/** The fighter on 1,1 of the dark room, a goblin in the darkness on 1,6 and another in the light on 3,1. */
private fun theDarkRoomWithTwoGoblins() = aFoggedFight(
    thePlayer(SRD_FIGHTER) to Square(1, 1), aGoblin() to Square(1, 6), aGoblin(GOBLIN_2) to Square(3, 1),
    rows = THE_DARK_ROOM,
)

/** The weapon attacks the turn going on in [fight] offers, by id. */
private fun attacksOffered(fight: DndState): List<String> =
    requireNotNull(THE_RULES.nextDecision(fight)).options.map { it.id.value }.filter { it.startsWith("weapon:") }

/** The Help the turn going on in [fight] offers, by id. */
private fun helpOffered(fight: DndState): List<String> =
    requireNotNull(THE_RULES.nextDecision(fight)).options.map { it.id.value }.filter { it.startsWith("tactic:help") }

/** Of everyone in this fight, those [side] knows of, by id. */
private fun DndState.knownTo(side: Actor.Side): List<ActorId> =
    actors.values.filter(knownBy(side, SRD_RULEBOOK)).map { it.id }

class KnownFoesTest {
    @Test
    fun `in fog the party knows itself and the goblin it sees`() {
        // Given
        val expected = listOf(PLAYER, GOBLIN_2)

        // When
        val actual = theRoomWithTwoGoblins().knownTo(Actor.Side.Party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblins know everyone, seen or not`() {
        // Given
        val expected = listOf(PLAYER, GOBLIN, GOBLIN_2)

        // When
        val actual = theRoomWithTwoGoblins().knownTo(Actor.Side.Enemy)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog the party knows every goblin`() {
        // Given
        val expected = listOf(PLAYER, GOBLIN, GOBLIN_2)

        // When
        val actual = theRoomWithTwoGoblins().unfogged().knownTo(Actor.Side.Party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter is offered no attack at a goblin in the darkness it doesn't see`() {
        // Given
        val expected = listOf("weapon:srd52:item/shortbow|goblin-2")

        // When
        val actual = attacksOffered(theDarkRoomWithTwoGoblins())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog the fighter is offered an attack at the goblin in the darkness too`() {
        // Given
        val expected = listOf("weapon:srd52:item/shortbow|goblin", "weapon:srd52:item/shortbow|goblin-2")

        // When
        val actual = attacksOffered(theDarkRoomWithTwoGoblins().unfogged())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter may help its ally only against a goblin it sees`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 4), anAlly() to Square(2, 4), aGoblin() to Square(1, 5),
            rows = THE_DARK_ROOM,
        )
        val expected = listOf("tactic:help|ally") to listOf("tactic:help|goblin", "tactic:help|ally")

        // When
        val actual = helpOffered(fight) to helpOffered(fight.unfogged())

        // Then
        assertEquals(expected, actual)
    }
}
