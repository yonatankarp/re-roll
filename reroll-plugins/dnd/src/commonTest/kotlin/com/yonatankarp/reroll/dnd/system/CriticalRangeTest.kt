package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.A_KEEN_FIRST_SUBCLASS
import com.yonatankarp.reroll.dnd.character.A_KEEN_SUBCLASS
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregenWith
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// With several features that widen its Critical Hits, a creature lands one on the lowest d20 any of them names. The
// fighter (longsword +5, +6 from level 5) on 5,5 at the ironclad (Armor Class 30) beside it on 5,4, which only a
// Critical Hit can hit.

private val PLAYER = ActorId.PLAYER

private fun theFighterWith(subclass: Subclass, fighterLevels: Int = 3, rogueLevels: Int = 0) = pregen(
    "fighter", "Human Fighter", fighterPregenWith(subclass, fighterLevels, rogueLevels).built(),
    "longsword", "shortbow", "chain-mail", "shield",
)

private fun DndState.longswordAtTheIronclad(face: Int) = attacked(this, PLAYER, LONGSWORD, GOBLIN, face)

private fun atTheIronclad(fighter: Pregen) =
    anArena(thePlayer(fighter) to Square(5, 5), aGoblin(statBlock = IRONCLAD_ID) to Square(5, 4))

class CriticalRangeTest {
    @Test
    fun `an 18 is a critical hit when the widest range comes last`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 18, 23, GOBLIN, 30, A_CRITICAL_HIT)), listOf(18))

        // When
        val actual = atTheIronclad(theFighterWith(A_KEEN_SUBCLASS)).longswordAtTheIronclad(18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an 18 is a critical hit when the widest range comes first`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 18, 23, GOBLIN, 30, A_CRITICAL_HIT)), listOf(18))

        // When
        val actual = atTheIronclad(theFighterWith(A_KEEN_FIRST_SUBCLASS)).longswordAtTheIronclad(18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 17 below every range misses`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 17, 22, GOBLIN, 30, A_MISS)), listOf(17))

        // When
        val actual = atTheIronclad(theFighterWith(A_KEEN_SUBCLASS)).longswordAtTheIronclad(17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at fighter level 5 the subclass's third range makes a 17 a critical hit`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 17, 23, GOBLIN, 30, A_CRITICAL_HIT)), listOf(17))

        // When
        val actual = atTheIronclad(theFighterWith(A_KEEN_SUBCLASS, fighterLevels = 5)).longswordAtTheIronclad(17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter 3 and rogue 2 has only its fighter levels' ranges, so a 17 misses`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 17, 23, GOBLIN, 30, A_MISS)), listOf(17))

        // When
        val actual =
            atTheIronclad(theFighterWith(A_KEEN_SUBCLASS, rogueLevels = 2)).longswordAtTheIronclad(17)

        // Then
        assertEquals(expected, actual)
    }
}
