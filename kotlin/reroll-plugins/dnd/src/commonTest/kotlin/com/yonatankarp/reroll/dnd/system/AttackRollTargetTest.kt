package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Who an attack roll is made at, and when none is made: a target already down is passed over for the attacker's
// first foe in the Initiative order still standing; an attacker down or dead, or one outside a fight, makes none. A
// creature with no square stands 0 feet from everyone. The goblin warrior's Scimitar (+4) from 5,4 unless the test
// says otherwise.

private val PLAYER = ActorId.PLAYER

/** An ally with no gear (Armor Class 11), behind the downed player from the goblin, so with half cover: 13. */
private fun aHitOnTheAlly(ally: ActorId) = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, ally, 13, A_HIT)), listOf(15))

private val NOTHING = Attacked(emptyList(), emptyList())

class AttackRollTargetTest {
    @Test
    fun `an attack at a downed player goes to its ally still standing`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), anAlly() to Square(20, 20),
        )
        val expected = aHitOnTheAlly(ALLY)

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the attack goes to the first foe still standing in the initiative order`() {
        // Given: the standing ally first in the order, between downed ones, and last after two downed ones
        val table = listOf(
            anArena(
                anAlly() to Square(20, 20), aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5),
                anAlly(ALLY_2) to Square(21, 21),
            ),
            anArena(
                aGoblin() to Square(5, 4), anAlly(ALLY_2, hp = 0) to Square(21, 21),
                thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), anAlly() to Square(20, 20),
                anAlly(ALLY_3) to Square(22, 22),
            ),
            anArena(
                aGoblin() to Square(5, 4), anAlly(ALLY_2, hp = 0) to Square(20, 20),
                thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), anAlly(ALLY_3, hp = 0) to Square(22, 22),
                anAlly() to Square(21, 21),
            ),
        )
        val expected = table.map { aHitOnTheAlly(ALLY) }

        // When
        val actual = table.map { attacked(it, GOBLIN, SCIMITAR, PLAYER, 15) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at a downed player with no foe of the goblin standing is not made`() {
        // Given: the other goblin standing is no foe of the attacker
        val fight = anArena(
            aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), aGoblin(GOBLIN_2) to Square(20, 20),
        )
        val expected = NOTHING

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally standing outside the initiative order is not attacked instead`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5))
            .withOutsider(anAlly(), Square(20, 20))
        val expected = NOTHING

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at a standing creature goes to it, not to the first foe`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(5, 3),
        )
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, ALLY, 11, A_HIT)), listOf(15))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ALLY, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a downed goblin makes no attack`() {
        // Given
        val fight = anArena(aGoblin(hp = 0) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = NOTHING

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying player makes no attack`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = NOTHING

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player dead of three failures makes no attack`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 0, failures = 3) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = NOTHING

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no attack is made outside a fight`() {
        // Given
        val outside = DndState(listOf(aGoblin(), thePlayer(SRD_FIGHTER)))
        val expected = NOTHING

        // When
        val actual = attacked(outside, GOBLIN, SCIMITAR, PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player unconscious above 0 hit points takes a critical hit from beside it`() {
        // Given
        val asleep = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Unconscious, by = GOBLIN)))
        val fight = anArena(aGoblin() to Square(5, 4), asleep to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_CRITICAL_HIT)), listOf(3, 15))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player unconscious above 0 hit points shot from 10 feet takes a plain hit`() {
        // Given
        val asleep = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Unconscious, by = GOBLIN)))
        val fight = anArena(aGoblin() to Square(5, 3), asleep to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, GOBLIN_SHORTBOW, 15, 19, PLAYER, 19, A_HIT)), listOf(3, 15))

        // When
        val actual = attacked(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an archer with no square stands beside every foe, so its shot has disadvantage`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin() to Square(5, 4)).withoutSquare(PLAYER)
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 3, 6, GOBLIN, 15, A_MISS)), listOf(15, 3))

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone target with no square is beside the archer, which also stands beside a foe, so the edges cancel`() {
        // Given
        val prone = aGoblin(effects = listOf(given(Condition.Prone, by = GOBLIN)))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 10), prone to Square(5, 4)).withoutSquare(GOBLIN)
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 3, 6, GOBLIN, 15, A_MISS)), listOf(3))

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }
}
