package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the d20 is added to and what it must reach: Exhaustion takes 2 off an attack roll for each level, and the
// Champion's Improved Critical lands a 19 as a Critical Hit whatever the Armor Class.

private val PLAYER = ActorId.PLAYER

/** The fighter pregen at level 3, a Champion, in its gear. */
private val THE_CHAMPION = pregen(
    "fighter", "Human Fighter", fighterPregen(3).built(), "longsword", "shortbow", "chain-mail", "shield",
)

/** The fighter pregen at level 2, before it chooses its subclass, in its gear. */
private val A_FIGHTER_AT_LEVEL_2 = pregen(
    "fighter", "Human Fighter", fighterPregen(2).built(), "longsword", "shortbow", "chain-mail", "shield",
)

class AttackRollBonusTest {
    @Test
    fun `two levels of exhaustion take 4 off the fighter's attack, which still hits on a 14`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, exhaustion = 2) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 14, 15, GOBLIN, 15, A_HIT)), listOf(14))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two levels of exhaustion leave the fighter's 13 short`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, exhaustion = 2) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 13, 14, GOBLIN, 15, A_MISS)), listOf(13))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `exhaustion takes 2 off a stat block's printed bonus too`() {
        // Given
        val fight = anArena(aGoblin(exhaustion = 1) to Square(5, 4), thePlayer(SRD_ROGUE) to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 11, 13, PLAYER, 14, A_MISS)), listOf(11))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an exhausted goblin still hits the rogue on a 12`() {
        // Given
        val fight = anArena(aGoblin(exhaustion = 1) to Square(5, 4), thePlayer(SRD_ROGUE) to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 12, 14, PLAYER, 14, A_HIT)), listOf(12))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion's 19 hits whatever the armor class, as a critical hit`() {
        // Given
        val fight = anArena(thePlayer(THE_CHAMPION) to Square(5, 5), aGoblin(statBlock = IRONCLAD_ID) to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 19, 24, GOBLIN, 30, A_CRITICAL_HIT)), listOf(19))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion's 18 short of the armor class misses`() {
        // Given
        val fight = anArena(thePlayer(THE_CHAMPION) to Square(5, 5), aGoblin(statBlock = IRONCLAD_ID) to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 18, 23, GOBLIN, 30, A_MISS)), listOf(18))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion's 19 that would hit anyway is a critical hit`() {
        // Given
        val fight = anArena(thePlayer(THE_CHAMPION) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 19, 24, GOBLIN, 15, A_CRITICAL_HIT)), listOf(19))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion's shot lands a 19 as a critical hit too`() {
        // Given
        val fight = anArena(thePlayer(THE_CHAMPION) to Square(5, 10), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 19, 22, GOBLIN, 15, A_CRITICAL_HIT)), listOf(19))

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion's unarmed strike lands a 19 as a critical hit too`() {
        // Given
        val fight = anArena(thePlayer(THE_CHAMPION) to Square(5, 5), aGoblin(statBlock = IRONCLAD_ID) to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, UNARMED_STRIKE, 19, 24, GOBLIN, 30, A_CRITICAL_HIT)), listOf(19))

        // When
        val actual = attacked(fight, PLAYER, UNARMED_STRIKE, GOBLIN, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 19 kept with disadvantage is still the champion's critical hit`() {
        // Given
        val poisoned = thePlayer(THE_CHAMPION, effects = listOf(given(Condition.Poisoned, by = GOBLIN)))
        val fight = anArena(poisoned to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 19, 24, GOBLIN, 15, A_CRITICAL_HIT, setAside = 20)), listOf(19, 20))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 19, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter before its subclass lands a 19 as a plain hit`() {
        // Given
        val fight = anArena(thePlayer(A_FIGHTER_AT_LEVEL_2) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 19, 24, GOBLIN, 15, A_HIT)), listOf(19))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 19)

        // Then
        assertEquals(expected, actual)
    }
}
