package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Cleave: once a turn, a melee hit is followed by an attack without the ability modifier's damage at another foe the
// fighter may attack, within 5 feet of the first and in the weapon's reach, the one with the fewest Hit Points (the
// first in the order among equals). The fighter mastering a greataxe on 5,5 and a goblin warrior hit on 5,4.

private val PLAYER = ActorId.PLAYER
private val NOTHING = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()
private val CLEAVE = Actor.TurnMark.of("mastery:cleave")

private fun cleavingTo(next: ActorId, weapon: String = "greataxe") =
    listOf(Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, CLEAVE))) to
        listOf(Next.Run(DndFrame.AttackRoll(PLAYER, swinging(weapon), next, withoutModifier = true)))

private fun aGreataxeHit(
    vararg others: Pair<Actor, Square>,
    fighter: Actor = theFighterMastering("greataxe"),
    goblin: Actor = aGoblin(),
) =
    anArena(fighter to Square(5, 5), goblin to Square(5, 4), *others).masteryOfTheHit(swinging("greataxe"), 7)

private fun DndState.hitWithTheGreataxe(withoutModifier: Boolean, critical: Boolean = false, vararg faces: Int) =
    MASTERY_RULES.runFrame(
        DndFrame.ApplyHit(PLAYER, swinging("greataxe"), GOBLIN, critical, Edge.None, withoutModifier), this,
        ScriptedDice(faces.toList()),
    ).events

class CleaveTest {
    @Test
    fun `the greataxe cleaves to a goblin beside the first`() {
        // Given
        val expected = cleavingTo(GOBLIN_2)

        // When
        val actual = aGreataxeHit(aGoblin(GOBLIN_2) to Square(6, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it cleaves to the goblin with the fewest hit points`() {
        // Given
        val expected = cleavingTo(GOBLIN_3)

        // When
        val actual = aGreataxeHit(aGoblin(GOBLIN_2) to Square(6, 4), aGoblin(GOBLIN_3, hp = 3) to Square(4, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it cleaves to the most hurt goblin when that goblin comes first in the order`() {
        // Given
        val expected = cleavingTo(GOBLIN_2)

        // When
        val actual = aGreataxeHit(aGoblin(GOBLIN_2, hp = 3) to Square(6, 4), aGoblin(GOBLIN_3) to Square(4, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it passes over the most hurt goblin when that goblin has the fighter charmed`() {
        // Given
        val charmed = theFighterMastering("greataxe").copy(effects = listOf(given(Condition.Charmed, by = GOBLIN_3)))
        val expected = cleavingTo(GOBLIN_2)

        // When
        val actual = aGreataxeHit(
            aGoblin(GOBLIN_2) to Square(6, 4), aGoblin(GOBLIN_3, hp = 3) to Square(4, 4), fighter = charmed,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `between goblins as hurt it cleaves to the first in the order`() {
        // Given
        val expected = cleavingTo(GOBLIN_2)

        // When
        val actual = aGreataxeHit(aGoblin(GOBLIN_2, hp = 5) to Square(6, 4), aGoblin(GOBLIN_3, hp = 5) to Square(4, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the first but out of the greataxe's reach is not cleaved to`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aGreataxeHit(aGoblin(GOBLIN_2) to Square(5, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in reach but not beside the first is not cleaved to`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aGreataxeHit(aGoblin(GOBLIN_2) to Square(4, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin down is not cleaved to`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aGreataxeHit(aGoblin(GOBLIN_2, hp = 0) to Square(6, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally beside the goblin is not cleaved to`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aGreataxeHit(anAlly() to Square(6, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having cleaved this turn the fighter does not cleave again`() {
        // Given
        val cleaved = theFighterMastering("greataxe").copy(usedThisTurn = listOf(CLEAVE))
        val expected = NOTHING

        // When
        val actual = aGreataxeHit(aGoblin(GOBLIN_2) to Square(6, 4), fighter = cleaved)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it cleaves on from a first goblin the hit dropped`() {
        // Given
        val expected = cleavingTo(GOBLIN_2)

        // When
        val actual = aGreataxeHit(aGoblin(GOBLIN_2) to Square(6, 4), goblin = aGoblin(hp = 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the halberd cleaves to a goblin 10 feet off, in its reach`() {
        // Given
        val fight = anArena(
            theFighterMastering("halberd") to Square(5, 5), aGoblin() to Square(5, 3), aGoblin(GOBLIN_2) to Square(6, 3),
        )
        val expected = cleavingTo(GOBLIN_2, "halberd")

        // When
        val actual = fight.masteryOfTheHit(swinging("halberd"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleaving attack deals no damage from the fighter's strength`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("savage-attacker"))),
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 6, critical = false, massive = false, type = DamageType.Slashing)),
        )

        // When
        val actual = aFighterWithA("greataxe").hitWithTheGreataxe(true, false, 6, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack with its modifier deals the fighter's strength as ever`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("savage-attacker"))),
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 9, critical = false, massive = false, type = DamageType.Slashing)),
        )

        // When
        val actual = aFighterWithA("greataxe").hitWithTheGreataxe(false, false, 6, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleaving critical hit doubles the dice and still leaves the strength out`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("savage-attacker"))),
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 12, critical = true, massive = false, type = DamageType.Slashing)),
        )

        // When
        val actual = aFighterWithA("greataxe", aGoblin(hp = 40)).hitWithTheGreataxe(true, true, 6, 6, 6, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll without its modifier hands its hit on without it too`() {
        // Given
        val expected = listOf(
            Next.Run(
                DndFrame.ApplyHit(
                    PLAYER, swinging("greataxe"), GOBLIN, critical = false, edge = Edge.None, withoutModifier = true,
                ),
            ),
        )

        // When
        val actual = MASTERY_RULES.runFrame(
            DndFrame.AttackRoll(PLAYER, swinging("greataxe"), GOBLIN, withoutModifier = true), aFighterWithA("greataxe"),
            ScriptedDice(listOf(10)),
        ).next

        // Then
        assertEquals(expected, actual)
    }
}
