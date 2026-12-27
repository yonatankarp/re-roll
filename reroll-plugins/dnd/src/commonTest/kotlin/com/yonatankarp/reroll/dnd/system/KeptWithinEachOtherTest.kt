package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The fear ring (KeptTogetherFixture): up to three foes within 30 feet, every two within 10 feet of each other. The
// wizard on 5,10; a goblin on 5,5 and goblin-2 on 7,5, 10 feet apart and 25 feet off; goblin-3 on 3,5, 10 feet from the
// goblin and 20 from goblin-2; a fourth on 5,3, 10 feet from the goblin but 35 from the wizard, past range.

private val FOURTH = goblinNumbered(4)

/** Whom [this] fight's player picks next for [spell] with the slot it would spend, having [picked] those. */
private fun DndState.thePlayersNextPick(spell: Spell, picked: List<ActorId>): ActorId? =
    nextPick(actors.getValue(ActorId.PLAYER), spell.id, null, picked, ARENA_RULEBOOK)

private fun theRingFight() = anArena(
    aWizardKnowingOnly(FEAR_RING) to Square(5, 10), aGoblin() to Square(5, 5), aGoblin(GOBLIN_2) to Square(7, 5),
    aGoblin(GOBLIN_3) to Square(3, 5), aGoblin(FOURTH) to Square(5, 3),
)

class KeptWithinEachOtherTest {
    @Test
    fun `with none picked the goblins in range may be added, not the one past it`() {
        // Given
        val fight = theRingFight()
        val expected = listOf("+goblin", "+goblin-2", "+goblin-3", "back")

        // When
        val actual = fight.pickOptions(FEAR_RING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once one is picked the goblins in range within 10 feet of it may be added, not one near it past range`() {
        // Given
        val fight = theRingFight()
        val expected = listOf("cast", "-goblin", "+goblin-2", "+goblin-3", "back")

        // When
        val actual = fight.pickOptions(FEAR_RING, listOf(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin within 10 feet of the first but farther from the second is not offered`() {
        // Given
        val fight = theRingFight()
        val expected = listOf("cast", "-goblin", "-goblin-2", "back")

        // When
        val actual = fight.pickOptions(FEAR_RING, listOf(GOBLIN, GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adding a goblin farther than 10 feet from one picked is refused`() {
        // Given
        val fight = theRingFight()

        // When
        val refused = assertFailsWith<Refusal> { fight.answering(FEAR_RING, "+goblin-3", listOf(GOBLIN, GOBLIN_2)) }

        // Then
        assertEquals("Not a choice of target now: +goblin-3", refused.message)
    }

    @Test
    fun `taking back the first keeps the other picks and measures from them`() {
        // Given
        val fight = theRingFight()
        val expected = listOf("cast", "+goblin", "-goblin-2", "back")

        // When
        val actual = fight.pickOptions(FEAR_RING, listOf(GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules pick the most goblins all within 10 feet of each other over a pair with one nearer to dropping`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(FEAR_RING) to Square(5, 10), aGoblin() to Square(5, 5), aGoblin(GOBLIN_2) to Square(7, 5),
            aGoblin(goblinNumbered(5)) to Square(6, 6), aGoblin(GOBLIN_3, hp = 4) to Square(2, 7), aGoblin(FOURTH) to Square(2, 8),
        )
        val expected = listOf(GOBLIN, GOBLIN_2, goblinNumbered(5))

        // When
        val actual = fight.thePlayersPicks(FEAR_RING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a group larger than the ring strikes counts only as many as it strikes`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(FEAR_RING) to Square(5, 10),
            aGoblin(goblinNumbered(1)) to Square(5, 5), aGoblin(goblinNumbered(2)) to Square(7, 5),
            aGoblin(goblinNumbered(3)) to Square(6, 6), aGoblin(goblinNumbered(4)) to Square(6, 4),
            aGoblin(goblinNumbered(5), hp = 4) to Square(10, 8), aGoblin(goblinNumbered(6)) to Square(11, 8),
            aGoblin(goblinNumbered(7)) to Square(10, 9),
        )
        val expected = listOf(goblinNumbered(5), goblinNumbered(6), goblinNumbered(7))

        // When
        val actual = fight.thePlayersPicks(FEAR_RING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules pick a pair over a lone goblin nearer to dropping`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(FEAR_RING) to Square(5, 10), aGoblin() to Square(5, 5), aGoblin(GOBLIN_2) to Square(6, 5),
            aGoblin(GOBLIN_3, hp = 4) to Square(1, 8),
        )
        val expected = listOf(GOBLIN, GOBLIN_2)

        // When
        val actual = fight.thePlayersPicks(FEAR_RING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three in a line with the ends 20 feet apart count as two together`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(FEAR_RING) to Square(10, 10),
            aGoblin(goblinNumbered(1)) to Square(8, 5), aGoblin(goblinNumbered(2)) to Square(10, 5), aGoblin(goblinNumbered(3)) to Square(12, 5),
            aGoblin(goblinNumbered(4), hp = 4) to Square(14, 8), aGoblin(goblinNumbered(5)) to Square(15, 8),
        )
        val expected = listOf(goblinNumbered(4), goblinNumbered(5))

        // When
        val actual = fight.thePlayersPicks(FEAR_RING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one picked a group past what is left counts only as many as are left`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(FEAR_RING) to Square(10, 10), aGoblin(goblinNumbered(1)) to Square(10, 5),
            aGoblin(goblinNumbered(2)) to Square(11, 4), aGoblin(goblinNumbered(3)) to Square(12, 4),
            aGoblin(goblinNumbered(4)) to Square(12, 5), aGoblin(goblinNumbered(5), hp = 4) to Square(8, 5),
            aGoblin(goblinNumbered(6)) to Square(8, 6),
        )
        val expected = goblinNumbered(5)

        // When
        val actual = fight.thePlayersNextPick(FEAR_RING, listOf(goblinNumbered(1)))

        // Then
        assertEquals(expected, actual)
    }
}
