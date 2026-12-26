package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The chain bolt (KeptTogetherFixture): up to three foes, the rest within 10 feet of the first. The wizard on 5,10; a
// goblin on 5,4, 30 feet off; another on 5,2, 40 feet off, past range but 10 feet from the first; a third on 9,8, 20
// feet off but 20 feet from the first.

private fun theChainFight(third: Int = 10) = anArena(
    aWizardKnowingOnly(CHAIN_BOLT) to Square(5, 10), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 2),
    aGoblin(GOBLIN_3, hp = third) to Square(9, 8),
)

class KeptNearTheFirstTest {
    @Test
    fun `with none picked the goblins in range may be added, not the one past it`() {
        // Given
        val fight = theChainFight()
        val expected = listOf("+goblin", "+goblin-3", "back")

        // When
        val actual = fight.pickOptions(CHAIN_BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the first is picked a goblin within 10 feet of it may be added though past range`() {
        // Given
        val fight = theChainFight()
        val expected = listOf("cast", "-goblin", "+goblin-2", "back")

        // When
        val actual = fight.pickOptions(CHAIN_BOLT, listOf(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in range but farther than 10 feet from the first is refused`() {
        // Given
        val fight = theChainFight()

        // When
        val refused = assertFailsWith<Refusal> { fight.answering(CHAIN_BOLT, "+goblin-3", listOf(GOBLIN)) }

        // Then
        assertEquals("Not a choice of target now: +goblin-3", refused.message)
    }

    @Test
    fun `a goblin within 10 feet of the first but behind a wall from it is not offered`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(CHAIN_BOLT) to Square(5, 10), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(7, 4),
            terrain = walledOn(Square(6, 3), Square(6, 4), Square(6, 5)),
        )
        val expected = listOf("cast", "-goblin", "back")

        // When
        val actual = fight.pickOptions(CHAIN_BOLT, listOf(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with fewer goblins near the first than the bolt strikes it is cast at those picked`() {
        // Given
        val fight = theChainFight()
        val expected = listOf("cast", "-goblin", "-goblin-2", "back")

        // When
        val actual = fight.pickOptions(CHAIN_BOLT, listOf(GOBLIN, GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a first past range, once the one before it is taken back, takes back every pick`() {
        // Given
        val fight = theChainFight()
        val expected = listOf("+goblin", "+goblin-3", "back")

        // When
        val actual = fight.pickOptions(CHAIN_BOLT, listOf(GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new first keeps only the picks within 10 feet of it`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(CHAIN_BOLT) to Square(5, 10), aGoblin() to Square(5, 5), aGoblin(GOBLIN_2) to Square(7, 5),
            aGoblin(GOBLIN_3) to Square(3, 5),
        )
        val expected = listOf("cast", "+goblin", "-goblin-2", "back") to "spell:test:spell/chain-bolt: choose up to 3 targets (1 of 3)."

        // When
        val asked = fight.askedBy(choosingTargets(CHAIN_BOLT.id, listOf(GOBLIN_2, GOBLIN_3)))
        val actual = asked.options.map { it.id.value } to asked.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a first keeping more goblins than the bolt strikes counts only as many as it strikes`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(CHAIN_BOLT) to Square(5, 10),
            aGoblin(goblinNumbered(1)) to Square(2, 5), aGoblin(goblinNumbered(2)) to Square(3, 5),
            aGoblin(goblinNumbered(3)) to Square(2, 6), aGoblin(goblinNumbered(4)) to Square(3, 6),
            aGoblin(goblinNumbered(5)) to Square(8, 5), aGoblin(goblinNumbered(6)) to Square(9, 5),
            aGoblin(goblinNumbered(7), hp = 4) to Square(8, 6),
        )
        val expected = goblinNumbered(7)

        // When
        val actual = fight.thePlayersPicks(CHAIN_BOLT).first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules pick the goblin keeping the most near it, then the one near it`() {
        // Given
        val fight = theChainFight(third = 4)
        val expected = listOf(GOBLIN, GOBLIN_2)

        // When
        val actual = fight.thePlayersPicks(CHAIN_BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of firsts keeping as many near them the rules pick the one nearest to dropping`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(CHAIN_BOLT) to Square(5, 10), aGoblin() to Square(5, 4), aGoblin(GOBLIN_3, hp = 4) to Square(9, 8),
        )
        val expected = listOf(GOBLIN_3)

        // When
        val actual = fight.thePlayersPicks(CHAIN_BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one roll of damage strikes each goblin picked, halved for the one that saves`() {
        // Given
        val fight = theChainFight()
        val expected = listOf(GOBLIN to 7, GOBLIN_2 to 3)

        // When
        val actual = fight.damageFrom(castingAtAll(CHAIN_BOLT, listOf(GOBLIN, GOBLIN_2)), 3, 4, 2, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing the bolt's targets is worth the goblins the wizard would pick`() {
        // Given
        val fight = theChainFight()
        val choosing = TurnChoice.Cast(CHAIN_BOLT.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))
        val expected = checkNotNull(fight.worthOfTheTurns(choosing))

        // When
        val actual = checkNotNull(
            anArena(
                aWizardKnowingOnly(CHAIN_BOLT) to Square(5, 10), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 2),
                aGoblin(GOBLIN_3) to Square(25, 25),
            ).worthOfTheTurns(choosing),
        )

        // Then
        assertEquals(expected, actual, 1e-9)
    }
}
