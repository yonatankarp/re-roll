package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A dying player's Death Saving Throws, with an ally standing and a goblin, both of whom only end their turns. Every
// expected roll is what the dice named give.

private val PLAYER = ActorId.PLAYER

private fun aDyingPlayer(successes: Int = 0, failures: Int = 0, exhaustion: Int = 0, ordeal: Int = 0) = aFight(
    fighter(PLAYER, hp = 0, successes = successes, failures = failures, exhaustion = exhaustion).copy(ordeal = ordeal),
    fighter(ALLY),
    goblin(),
)

private fun rolled(counts: Int, total: Int = counts): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.DeathSaveRolled(PLAYER, face(counts), total))

private val DEFEATED = Occurrence.Told(NarrativeEvent.ActorDefeated(PLAYER))

private val PARTY_DEFEATED = Occurrence.Told(NarrativeEvent.PartyDefeated)

/** A turn of the player's: its Death Saving Throw as [saved] says, then the turn passed on. */
private fun aTurnSaving(vararg saved: Occurrence<DndEvent>) = saved.toList() + Occurrence.Own(DndEvent.TurnAdvanced)

/** The player's Death Saving Throw in [fight] on a d20 showing [face]: what happened and what runs next. */
private fun savingOn(fight: DndState, face: Int) =
    THE_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.DeathSave), fight, ScriptedDice(listOf(face)))
        .let { it.events to it.next }

private val THEN_THE_TURN_ENDS = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.EndTurn))

/** The player's Death Saving Throws as the fight is played from [fight] for [turns] decisions on the seed named. */
private fun deathSavesOn(fight: DndState, seed: String, turns: Int): Pair<List<List<Occurrence<DndEvent>>>, Actor> {
    val (taken, after) = played(fight, turns, seeded(seed))
    return taken.filter { it.actor == PLAYER }.map { it.events } to after.actors.getValue(PLAYER)
}

class DeathSavingTest {
    @Test
    fun `a natural 20 is rolled, then whether the fight is over, then the turn ends`() {
        // Given
        val expected = listOf(rolled(20)) to THEN_THE_TURN_ENDS

        // When
        val actual = savingOn(aDyingPlayer(failures = 2), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 at two failures defeats the player`() {
        // Given
        val expected = listOf(rolled(1), DEFEATED) to THEN_THE_TURN_ENDS

        // When
        val actual = savingOn(aDyingPlayer(failures = 2), 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 at one failure makes three and defeats the player`() {
        // Given
        val expected = listOf(rolled(1), DEFEATED) to THEN_THE_TURN_ENDS

        // When
        val actual = savingOn(aDyingPlayer(successes = 2, failures = 1), 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a third failure defeats the player`() {
        // Given
        val expected = listOf(rolled(9), DEFEATED) to THEN_THE_TURN_ENDS

        // When
        val actual = savingOn(aDyingPlayer(failures = 2), 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second failure is only rolled`() {
        // Given
        val expected = listOf(rolled(2)) to THEN_THE_TURN_ENDS

        // When
        val actual = savingOn(aDyingPlayer(failures = 1), 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a third success is only rolled`() {
        // Given
        val expected = listOf(rolled(10)) to THEN_THE_TURN_ENDS

        // When
        val actual = savingOn(aDyingPlayer(successes = 2), 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two levels of exhaustion take 4 off a death saving throw`() {
        // Given
        val expected = listOf(rolled(12, total = 8)) to THEN_THE_TURN_ENDS

        // When
        val actual = savingOn(aDyingPlayer(exhaustion = 2), 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ordeal of 4 takes 4 off a death saving throw too`() {
        // Given
        val expected = listOf(rolled(12, total = 8)) to THEN_THE_TURN_ENDS

        // When
        val actual = savingOn(aDyingPlayer(ordeal = 4), 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying player fails three times over four rounds and dies, which defeats the party`() {
        // Given
        val expected = listOf(
            aTurnSaving(rolled(2)), aTurnSaving(rolled(9)), aTurnSaving(rolled(15)),
            aTurnSaving(rolled(9), DEFEATED, PARTY_DEFEATED),
        ) to fighter(PLAYER, hp = 0, successes = 1, failures = 3)

        // When
        val actual = deathSavesOn(aDyingPlayer(), "dying-0", turns = 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying player succeeds three times and is stable, its turns passed over after`() {
        // Given
        val expected = listOf(
            aTurnSaving(rolled(4)), aTurnSaving(rolled(17)), aTurnSaving(rolled(10)), aTurnSaving(rolled(19)),
        ) to fighter(PLAYER, hp = 0, successes = 3, failures = 1)

        // When
        val actual = deathSavesOn(aDyingPlayer(), "dying-6", turns = 16)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying player rolls a natural 20 and is back up at 1 hit point`() {
        // Given
        val expected = listOf(aTurnSaving(rolled(8)), aTurnSaving(rolled(20))) to fighter(PLAYER, hp = 1)

        // When
        val actual = deathSavesOn(aDyingPlayer(), "dying-1", turns = 4)

        // Then
        assertEquals(expected, actual)
    }
}
