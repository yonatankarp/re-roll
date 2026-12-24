package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Hit Points above a maximum that fell: Aid raises a fighter's maximum of 12 by 5 until the fight ends, so as it ends,
// however it ends, each who stays with more Hit Points than 12 falls to 12, unseen, after the fight's end and before
// anything found. The fighter and its fighter ally, each of 12 Hit Points unaided, and a goblin.

private val PLAYER = ActorId.PLAYER

private val AIDED = listOf(
    ActiveEffect(
        ActiveEffect.Source.of("spell:srd52:spell/aid"), PLAYER, ActiveEffect.What.Changes(Modifier.MaxHpBonus(5)),
        ActiveEffect.Lasts.UntilEnded,
    ),
)

private fun ended(outcome: Encounter.Outcome): List<Occurrence<DndEvent>> =
    listOf(Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, outcome)), Occurrence.Own(DndEvent.CombatEnded))

private fun lowered(actor: ActorId) = Occurrence.Own(DndEvent.HitPointsLowered(actor, 12))

/** The fight won over a dead goblin, the fighter aided at [hp] and its ally at [allyHp] (unaided when null). */
private fun wonWith(hp: Int, allyHp: Int? = null, loot: DndEncounter.Loot? = null): DndState {
    val ally = allyHp?.let { listOf(fighter(ALLY, hp = it, effects = AIDED)) }.orEmpty()
    return aFight(fighter(PLAYER, hp = hp, effects = AIDED), *ally.toTypedArray(), goblin(hp = 0), loot = loot)
}

private fun checked(fight: DndState) = THE_RULES.runFrame(DndFrame.CheckCombatEnd, fight, noDice()).events

class MaximumFallenTest {
    @Test
    fun `an aided fighter at 17 falls to 12 as the fight is won`() {
        // Given
        val fight = wonWith(hp = 17)
        val expected = ended(Encounter.Outcome.Victory) + lowered(PLAYER)

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aided fighter at 13 falls to 12`() {
        // Given
        val fight = wonWith(hp = 13)
        val expected = ended(Encounter.Outcome.Victory) + lowered(PLAYER)

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aided fighter at 12 keeps its hit points`() {
        // Given
        val fight = wonWith(hp = 12)
        val expected = ended(Encounter.Outcome.Victory)

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aided fighter and its aided ally each fall, in the party's order`() {
        // Given
        val fight = wonWith(hp = 17, allyHp = 15)
        val expected = ended(Encounter.Outcome.Victory) + lowered(PLAYER) + lowered(ALLY)

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fall comes before the loot is found`() {
        // Given
        val potion = listOf(srdItem("potion-of-healing"))
        val fight = wonWith(hp = 17, loot = DndEncounter.Loot(Coins.of(100), potion))
        val expected = ended(Encounter.Outcome.Victory) + lowered(PLAYER) +
            Occurrence.Own(DndEvent.TreasureFound(PLAYER, Coins.of(100), potion, emptyList()))

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aided fighter fleeing at 17 falls to 12`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 17, effects = AIDED), goblin())
        val expected = ended(Encounter.Outcome.Flee) + leavingUntouched(GOBLIN) + lowered(PLAYER)

        // When
        val actual = THE_RULES.runFrame(DndFrame.Escape(PLAYER), fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aided fighter at 17 falls to 12 as a stand-off ends the fight`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 17, effects = AIDED), goblin(), index = 1, calmRounds = 9)
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced)) + ended(Encounter.Outcome.Victory) + lowered(PLAYER)

        // When
        val actual = THE_RULES.runFrame(DndFrame.FinishTurn, fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter at 17 lowered to 12 has 12`() {
        // Given
        val fight = wonWith(hp = 17).apply(DndEvent.CombatEnded)
        val expected = 12

        // When
        val actual = fight.apply(DndEvent.HitPointsLowered(PLAYER, 12)).actors.getValue(PLAYER).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter at 12 lowered to 12 keeps 12`() {
        // Given
        val fight = wonWith(hp = 12).apply(DndEvent.CombatEnded)
        val expected = 12

        // When
        val actual = fight.apply(DndEvent.HitPointsLowered(PLAYER, 12)).actors.getValue(PLAYER).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points lowered to more than the fighter has are refused`() {
        // Given
        val fight = wonWith(hp = 12).apply(DndEvent.CombatEnded)
        val expected = "player's Hit Points can't be lowered to more"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { fight.apply(DndEvent.HitPointsLowered(PLAYER, 13)) }.message

        // Then
        assertEquals(expected, actual)
    }
}
