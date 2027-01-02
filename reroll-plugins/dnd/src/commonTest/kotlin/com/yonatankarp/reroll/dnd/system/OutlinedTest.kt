package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What being outlined, as by Faerie Fire, does to a creature: whoever sees it attacks it with Advantage, and neither
// being Invisible nor having hidden does anything for it. The fighter has Armor Class 19 and a longsword at +5
// (shortbow +3); a goblin has Armor Class 15 and a Scimitar at +4.

private val PLAYER = ActorId.PLAYER

class OutlinedTest {
    @Test
    fun `the fighter swings with advantage at an outlined goblin`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblin(effects = outlinedBy()) to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 4)), listOf(4, 15))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible goblin outlined is swung at with advantage`() {
        // Given
        val invisible = aGoblin(effects = outlinedBy() + given(Condition.Invisible, by = GOBLIN))
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), invisible to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 4)), listOf(4, 15))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible goblin outlined slashes with no advantage`() {
        // Given
        val invisible = aGoblin(effects = outlinedBy() + given(Condition.Invisible, by = GOBLIN))
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), invisible to Square(5, 4))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 4, 8, PLAYER, 19, A_MISS)), listOf(4))

        // When
        val actual = fight.attackRolled(GOBLIN, SCIMITAR, PLAYER, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded fighter does not see the outline, so swings at it with disadvantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Blinded) to Square(5, 5), aGoblin(effects = outlinedBy()) to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 4, 9, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 4))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin outlined in the darkness is seen by its own light and shot at with advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblin(effects = outlinedBy()) to Square(5, 15))
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 15, 18, GOBLIN, 15, A_HIT, setAside = 4)), listOf(4, 15))

        // When
        val actual = fight.attackRolled(PLAYER, SHORTBOW, GOBLIN, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the judge expects an outlined goblin to be swung at with advantage, but not by a blinded fighter`() {
        // Given
        val outlined = aGoblin(effects = outlinedBy()) to Square(5, 4)
        // The longsword's +5 against Armor Class 15 with Advantage, and with Disadvantage.
        val expected = listOf(7.3793671875000015, 2.7990703125000005)

        // When
        val actual = listOf(theFighterWho(), theFighterWho(Condition.Blinded)).map {
            aDarkenedArena(it to Square(5, 5), outlined).likelyDamageOf()
        }

        // Then
        assertEquals(expected, actual)
    }
}
