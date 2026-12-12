package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// How the target's state is likely to edge the attacks at it, as the judge of a fight weighs it before anyone moves. The
// fighter (longsword +5, 1d8+3) on 5,5 against a goblin warrior (Armor Class 15) far off on 5,15, or a goblin warrior
// or archer attacking the fighter (Armor Class 19). Where every hit is a Critical Hit, the expected values are the
// TypeScript's own critical hit on average over every face, times the chance to hit.

private val PLAYER = ActorId.PLAYER
private const val UNHAMPERED = 5.089218750000001
private const val WITH_ADVANTAGE = 7.3793671875000015
private const val ROUNDING = 1e-12
private const val CRITICAL_UP_CLOSE = 11.041948242187502
private const val WITH_DISADVANTAGE = 2.7990703125000005

class ThreatTargetEdgeTest {
    @Test
    fun `a restrained goblin is likely to be hit with advantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Restrained, by = PLAYER)))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed goblin is likely to be hit with advantage, critically from beside it`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Paralyzed, by = PLAYER)))
        val expected = CRITICAL_UP_CLOSE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned goblin is likely to be hit with advantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Stunned, by = PLAYER)))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious goblin is likely to be hit with advantage, critically from beside it`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Unconscious, by = PLAYER)))
        val expected = CRITICAL_UP_CLOSE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin is likely to be hit with advantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Blinded, by = PLAYER)))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible goblin is likely to be hit with disadvantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Invisible, by = PLAYER)))
        val expected = WITH_DISADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated goblin is no easier to hit`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Incapacitated, by = PLAYER)))
        val expected = UNHAMPERED

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned goblin is no easier to hit`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Poisoned, by = PLAYER)))
        val expected = UNHAMPERED

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone goblin far off is likely to be hit with advantage, the fighter stepping beside it`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Prone, by = PLAYER)))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodging goblin is likely to be hit with disadvantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(tookThe(Tactic.Dodge, by = GOBLIN)))
        val expected = WITH_DISADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin a helper opened is likely to be hit with advantage`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(openedBy(ALLY)))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin far off is likely to slash at a prone fighter with advantage, adding its 1d4`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(given(Condition.Prone, by = GOBLIN)))
        val expected = 4.284000000000001

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer far off is likely to shoot a prone fighter with disadvantage`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 15), effects = listOf(given(Condition.Prone, by = GOBLIN)))
        val expected = 0.51975

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer beside a prone fighter shoots with neither edge`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 4), effects = listOf(given(Condition.Prone, by = GOBLIN)))
        val expected = 1.7325000000000002

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin whose scimitar reaches 10 feet is likely to strike a prone fighter from there, with disadvantage`() {
        // Given
        val fight = theFighterFacing(aPikeGoblin() to Square(5, 15), effects = listOf(given(Condition.Prone, by = GOBLIN)))
        val expected = 0.51975

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer far off is likely to shoot a paralyzed fighter with advantage, its hits critical only on a 20`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 15), effects = listOf(given(Condition.Paralyzed, by = GOBLIN)))
        val expected = 4.284000000000001

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer beside a paralyzed fighter is likely to hit it critically every time`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 6), effects = listOf(given(Condition.Paralyzed, by = GOBLIN)))
        val expected = 7.14

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual, ROUNDING)
    }

    @Test
    fun `the rogue beside a paralyzed goblin is likely to hit it critically, its sneak attack dice twice over`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_ROGUE) to Square(5, 5), aGoblin(effects = listOf(given(Condition.Paralyzed, by = PLAYER))) to Square(5, 6),
        )
        val expected = 14.651601080246914

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual, ROUNDING)
    }

    @Test
    fun `a goblin beside the paralyzed fighter it marked is likely to hit it critically, its mark's dice twice over`() {
        // Given
        val fight = theFighterFacing(
            aGoblin() to Square(5, 6), effects = listOf(given(Condition.Paralyzed, by = GOBLIN), markedBy(GOBLIN)),
        )
        val expected = 10.71

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual, ROUNDING)
    }
}

/** A mark [marker] left on a creature: 1d6 Force on each of its hits, as Hunter's Mark leaves. */
private fun markedBy(marker: ActorId) = ActiveEffect(
    MARKING, marker, ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force)),
    ActiveEffect.Lasts.UntilEnded,
)
