package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// How the attacker's state is likely to edge its attacks, as the judge of a fight weighs it before anyone moves. The
// fighter (longsword +5, 1d8+3) on 5,5 against a goblin warrior (Armor Class 15) far off on 5,15, or a goblin archer
// (shortbow +4, 1d6+2) shooting the fighter (Armor Class 19).

private val PLAYER = ActorId.PLAYER
private const val UNHAMPERED = 5.089218750000001
private const val WITH_ADVANTAGE = 7.3793671875000015
private const val WITH_DISADVANTAGE = 2.7990703125000005
private const val SLASHED_OR_SHOT = 1.7325000000000002
private const val SHOT_WITH_DISADVANTAGE = 0.51975
private const val CROWDED_AMONG_THREE = 2.0597499999999997

class ThreatAttackerEdgeTest {
    @Test
    fun `a poisoned fighter is likely to swing with disadvantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(given(Condition.Poisoned, by = GOBLIN)))
        val expected = WITH_DISADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frightened fighter is likely to swing with disadvantage, though its fear is far off`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(given(Condition.Frightened, by = GOBLIN)))
        val expected = WITH_DISADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin frightened of the fighter's ally is likely to slash at both with disadvantage`() {
        // Given
        val fight = theFighterFacing(
            aFarGoblin(given(Condition.Frightened, by = ALLY)), anAlly() to Square(20, 20),
        )
        val expected = 1.67475

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin frightened of the fighter's ally that died slashes with neither edge, its fear out of sight`() {
        // Given
        val fight = theFighterFacing(
            aFarGoblin(given(Condition.Frightened, by = ALLY)), anAlly(hp = 0, failures = 3) to Square(20, 20),
        )
        val expected = SLASHED_OR_SHOT

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone fighter is likely to swing with disadvantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(given(Condition.Prone, by = GOBLIN)))
        val expected = WITH_DISADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained fighter is likely to swing with disadvantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(given(Condition.Restrained, by = GOBLIN)))
        val expected = WITH_DISADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded fighter is likely to swing with disadvantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(given(Condition.Blinded, by = GOBLIN)))
        val expected = WITH_DISADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter is likely to swing with advantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(given(Condition.Invisible, by = GOBLIN)))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter grappled by the goblin it fights swings as it would`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(given(Condition.Grappled, by = GOBLIN)))
        val expected = UNHAMPERED

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter grappled by one goblin swings with disadvantage at the other only`() {
        // Given
        val fight = theFighterFacing(
            aFarGoblin(), aGoblin(GOBLIN_2) to Square(5, 4), effects = listOf(given(Condition.Grappled, by = GOBLIN_2)),
        )
        val expected = 3.9441445312500005

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter facing a foe another creature vexed is not likely to swing with advantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(vexing(ALLY)))
        val expected = theFighterFacing(aFarGoblin()).threatOf()

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter facing the foe it vexed is likely to swing with advantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(vexing(PLAYER)))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sapped fighter is likely to swing with disadvantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(sappedBy(GOBLIN)))
        val expected = WITH_DISADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned fighter at a prone goblin beside it swings with neither edge`() {
        // Given
        val fight = theFighterFacing(
            aGoblin(effects = listOf(given(Condition.Prone, by = PLAYER))) to Square(5, 4),
            effects = listOf(given(Condition.Poisoned, by = GOBLIN)),
        )
        val expected = UNHAMPERED

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer beside the fighter is likely to shoot with disadvantage`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 4))
        val expected = SHOT_WITH_DISADVANTAGE

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer far off shoots with neither edge`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 15))
        val expected = SLASHED_OR_SHOT

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer with the fighter's ally beside it shoots both with disadvantage`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 15), anAlly() to Square(5, 14))
        val expected = 1.67475

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer beside a stunned ally of the fighter shoots it with advantage, adding its 1d4, and no disadvantage`() {
        // Given
        val stunned = anAlly().copy(effects = listOf(given(Condition.Stunned, by = GOBLIN)))
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 15), stunned to Square(5, 14))
        val expected = 4.68825

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer with another goblin beside it shoots with neither edge`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 15), aGoblin(GOBLIN_2) to Square(5, 14))
        val expected = SLASHED_OR_SHOT

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer with the first of its foes beside it shoots all of them with disadvantage`() {
        // Given
        val fight = anArena(
            anAlly() to Square(5, 14), thePlayer(SRD_FIGHTER) to Square(5, 5), anArcherGoblin() to Square(5, 15),
            anAlly(ALLY_2) to Square(20, 20),
        )
        val expected = CROWDED_AMONG_THREE

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer with the middle one of its foes beside it shoots all of them with disadvantage`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 15), anAlly() to Square(5, 14), anAlly(ALLY_2) to Square(20, 20))
        val expected = CROWDED_AMONG_THREE

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }
}
