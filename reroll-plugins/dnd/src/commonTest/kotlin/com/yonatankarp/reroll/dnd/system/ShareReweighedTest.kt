package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight's share of damage is weighed on the foes the party sees. When it first sees one more, the share is weighed
// again, at the difficulty's own share, on all it sees then, and kept only if lower. The room, the fighter on 1,0
// seeing one goblin on 4,0; five more stand beyond the wall on 8,1, 9,1, 10,1, 9,2 and 10,2, seen from the door.

private val PLAYER = ActorId.PLAYER

/** The fighter facing one goblin it sees and five beyond the wall, at Normal unless the test says otherwise. */
private fun aCrowdBeyondTheWall(): DndState = aFoggedFight(
    thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(4, 0),
    *listOf(Square(8, 1), Square(9, 1), Square(10, 1), Square(9, 2), Square(10, 2))
        .mapIndexed { place, at -> aGoblin(ActorId("goblin-${place + 2}")) to at }.toTypedArray(),
)

/** The share the fog lowered the fight's to once the fighter walked to [to], if it did. */
private fun DndState.loweredWalking(to: Square): PartyShare? =
    revealedWalking(PLAYER, to).filterIsInstance<DndEvent.DamageShareLowered>().singleOrNull()?.share

class ShareReweighedTest {
    @Test
    fun `seeing five more goblins at normal lowers the share`() {
        // Given
        val expected = PartyShare.of(0.11279999999999998)

        // When
        val actual = aCrowdBeyondTheWall().loweredWalking(Square(3, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `seeing five more goblins in a story lowers the share from the story's own`() {
        // Given
        val expected = PartyShare.of(0.028199999999999996)

        // When
        val actual = aCrowdBeyondTheWall().at(Difficulty.Story).loweredWalking(Square(3, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `seeing five more goblins when hard lowers the share from hard's own`() {
        // Given
        val expected = PartyShare.of(0.141)

        // When
        val actual = aCrowdBeyondTheWall().at(Difficulty.Hard).loweredWalking(Square(3, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a share already lower than the one weighed again is kept`() {
        // Given
        val expected: PartyShare? = null

        // When
        val actual = aCrowdBeyondTheWall().weighedAt(PartyShare.of(0.05)).loweredWalking(Square(3, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a share just above the one weighed again is lowered to it`() {
        // Given
        val expected = PartyShare.of(0.11279999999999998)

        // When
        val actual = aCrowdBeyondTheWall().weighedAt(PartyShare.of(0.1129)).loweredWalking(Square(3, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking where no new goblin is seen weighs nothing again`() {
        // Given
        val expected: PartyShare? = null

        // When
        val actual = aCrowdBeyondTheWall().loweredWalking(Square(2, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping on while seeing the same goblins weighs nothing again`() {
        // Given
        val crowd = aCrowdBeyondTheWall()
        val fight = crowd.apply(DndEvent.Moved(PLAYER, Square(3, 3), 0))
        val expected: PartyShare? = null

        // When
        val actual = fight.loweredWalking(Square(2, 3))

        // Then
        assertEquals(expected, actual)
    }
}
