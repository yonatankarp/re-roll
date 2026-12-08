package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.ELDRITCH_BLAST
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What a warlock companion casts: Poison Spray's d12 at a goblin within its 30 feet, Eldritch Blast at one farther off,
// both beams of Eldritch Blast at level 5 even at Disadvantage on a nearly dead goblin beside it, and with Eldritch
// Spear, Poison Spray at 50 feet. The warlock as companion on 5,5 on open ground of 60 by 60, the player far off on
// 20,20, a goblin warrior where the test says.

private fun fightWith(warlockLevel: Int, goblinAt: Square, goblinHp: Int, riding: Boolean = false) = theCompanionAmong(
    aWarlock(aWarlockBuild(level = warlockLevel, riding = riding)), aGoblin(hp = goblinHp) to goblinAt, terrain = openGround(60, 60),
)

private fun casting(action: KnownAction.Id) = Option.Id("${action.key}|goblin")

class EldritchBlastPolicyTest {
    @Test
    fun `at level 1 a goblin 25 feet off takes poison spray`() {
        // Given
        val expected = casting(CAST_POISON_SPRAY)

        // When
        val actual = fightWith(1, Square(5, 0), goblinHp = 7).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 1 a goblin 50 feet off takes eldritch blast`() {
        // Given
        val expected = casting(CAST_ELDRITCH_BLAST)

        // When
        val actual = fightWith(1, Square(5, 15), goblinHp = 7).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 5 a goblin on 2 hit points beside the warlock takes both beams of eldritch blast`() {
        // Given
        val expected = casting(CAST_ELDRITCH_BLAST)

        // When
        val actual = fightWith(5, Square(5, 4), goblinHp = 2).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 5 a goblin on 7 hit points beside the warlock takes poison spray`() {
        // Given
        val expected = casting(CAST_POISON_SPRAY)

        // When
        val actual = fightWith(5, Square(5, 4), goblinHp = 7).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with eldritch spear a goblin 50 feet off takes poison spray`() {
        // Given
        val expected = casting(CAST_POISON_SPRAY)

        // When
        val actual = fightWith(2, Square(5, 15), goblinHp = 7, riding = true).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 5 eldritch blast's two beams are worth fire bolt's 2d10, so the one known first is cast`() {
        // Given
        val expected = casting(CAST_ELDRITCH_BLAST)

        // When
        val warlock = aWarlock(aWarlockBuild(level = 5, cantrips = listOf(ELDRITCH_BLAST, FIRE_BOLT)))
        val actual = theCompanionAmong(warlock, aGoblin(hp = 20) to Square(5, 15), terrain = openGround(60, 60)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
