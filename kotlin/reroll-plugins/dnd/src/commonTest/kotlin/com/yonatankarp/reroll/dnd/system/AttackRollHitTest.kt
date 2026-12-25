package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The hit test: a d20 plus the attack's bonus against the target's Armor Class. The goblin's Scimitar (+4) at each
// pregen beside it, and each pregen's weapon or spell at a goblin warrior (Armor Class 15). The goblin stands on 5,4,
// a pregen in melee on 5,5.

private val PLAYER = ActorId.PLAYER

private fun theGoblinBeside(pregen: Pregen) =
    anArena(aGoblin() to Square(5, 4), thePlayer(pregen) to Square(5, 5))

private fun theAvatar() = aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH)

private fun beside(pregen: Pregen) =
    anArena(thePlayer(pregen) to Square(5, 5), aGoblin() to Square(5, 4))

class AttackRollHitTest {
    @Test
    fun `the goblin's scimitar hits the fighter at exactly its armor class of 19`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT)), listOf(15))

        // When
        val actual = attacked(theGoblinBeside(SRD_FIGHTER), GOBLIN, SCIMITAR, PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's scimitar one short of the fighter's armor class misses`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 14, 18, PLAYER, 19, A_MISS)), listOf(14))

        // When
        val actual = attacked(theGoblinBeside(SRD_FIGHTER), GOBLIN, SCIMITAR, PLAYER, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's scimitar hits the rogue in leather at 14`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 14, A_HIT)), listOf(10))

        // When
        val actual = attacked(theGoblinBeside(SRD_ROGUE), GOBLIN, SCIMITAR, PLAYER, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's scimitar misses the cleric in scale mail with a shield at 15`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 11, 15, PLAYER, 16, A_MISS)), listOf(11))

        // When
        val actual = attacked(theGoblinBeside(SRD_CLERIC), GOBLIN, SCIMITAR, PLAYER, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's scimitar hits the cleric at 16`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 12, 16, PLAYER, 16, A_HIT)), listOf(12))

        // When
        val actual = attacked(theGoblinBeside(SRD_CLERIC), GOBLIN, SCIMITAR, PLAYER, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's scimitar misses the unarmoured wizard one short of 12`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 7, 11, PLAYER, 12, A_MISS)), listOf(7))

        // When
        val actual = attacked(theGoblinBeside(SRD_WIZARD), GOBLIN, SCIMITAR, PLAYER, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's longsword hits the goblin at exactly 15`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = attacked(beside(SRD_FIGHTER), PLAYER, LONGSWORD, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's longsword one short of the goblin's armor class misses`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 9, 14, GOBLIN, 15, A_MISS)), listOf(9))

        // When
        val actual = attacked(beside(SRD_FIGHTER), PLAYER, LONGSWORD, GOBLIN, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's shortsword hits with its dexterity`() {
        // Given
        val expected = Attacked(listOf(lightAttack(PLAYER, SHORTSWORD), reported(PLAYER, SHORTSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = attacked(beside(SRD_ROGUE), PLAYER, SHORTSWORD, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric's mace adds 3 and hits on a 12`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, MACE, 12, 15, GOBLIN, 15, A_HIT)), listOf(12))

        // When
        val actual = attacked(beside(SRD_CLERIC), PLAYER, MACE, GOBLIN, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric's mace misses on an 11`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, MACE, 11, 14, GOBLIN, 15, A_MISS)), listOf(11))

        // When
        val actual = attacked(beside(SRD_CLERIC), PLAYER, MACE, GOBLIN, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's dagger adds 4 and hits on an 11`() {
        // Given
        val expected = Attacked(listOf(lightAttack(PLAYER, DAGGER), reported(PLAYER, DAGGER, 11, 15, GOBLIN, 15, A_HIT)), listOf(11))

        // When
        val actual = attacked(beside(SRD_WIZARD), PLAYER, DAGGER, GOBLIN, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's fire bolt hits from 30 feet with its spell attack bonus`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 10), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, CAST_FIRE_BOLT, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = attacked(fight, PLAYER, CAST_FIRE_BOLT, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's dagger thrown from 20 feet misses on a 10`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 8), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(lightAttack(PLAYER, THROWN_DAGGER), reported(PLAYER, THROWN_DAGGER, 10, 14, GOBLIN, 15, A_MISS)), listOf(10))

        // When
        val actual = attacked(fight, PLAYER, THROWN_DAGGER, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 misses whatever the total`() {
        // Given
        val fight = anArena(theAvatar() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Attacked(listOf(reported(AVATAR, REAPING_SCYTHE, 1, 31, PLAYER, 19, A_MISS)), listOf(1))

        // When
        val actual = attacked(fight, AVATAR, REAPING_SCYTHE, PLAYER, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 2 hits when the total reaches the armor class`() {
        // Given
        val fight = anArena(theAvatar() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Attacked(listOf(reported(AVATAR, REAPING_SCYTHE, 2, 32, PLAYER, 19, A_HIT)), listOf(2))

        // When
        val actual = attacked(fight, AVATAR, REAPING_SCYTHE, PLAYER, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 20 hits whatever the armor class, as a critical hit`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(statBlock = IRONCLAD_ID) to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 20, 25, GOBLIN, 30, A_CRITICAL_HIT)), listOf(20))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the avatar's scythe, an automatic hit, lands no critical hit on a natural 20`() {
        // Given
        val fight = anArena(theAvatar() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Attacked(listOf(reported(AVATAR, REAPING_SCYTHE, 20, 50, PLAYER, 19, A_HIT)), listOf(20))

        // When
        val actual = attacked(fight, AVATAR, REAPING_SCYTHE, PLAYER, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the avatar's scythe lands no critical hit on a paralyzed fighter beside it`() {
        // Given: Advantage on the Paralyzed fighter, both d20s showing 2
        val fight = anArena(
            theAvatar() to Square(5, 4), thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Paralyzed, by = GOBLIN))) to Square(5, 5),
        )
        val expected = Attacked(listOf(reported(AVATAR, REAPING_SCYTHE, 2, 32, PLAYER, 19, A_HIT, setAside = 2)), listOf(2, 2))

        // When
        val actual = attacked(fight, AVATAR, REAPING_SCYTHE, PLAYER, 2, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 19 short of the armor class misses`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(statBlock = IRONCLAD_ID) to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 19, 24, GOBLIN, 30, A_MISS)), listOf(19))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 20 that would hit anyway is a critical hit`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 20, 24, PLAYER, 19, A_CRITICAL_HIT)), listOf(20))

        // When
        val actual = attacked(theGoblinBeside(SRD_FIGHTER), GOBLIN, SCIMITAR, PLAYER, 20)

        // Then
        assertEquals(expected, actual)
    }
}
