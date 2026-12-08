package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin asleep under the wizard's Sleep: its save again at the end of its turn, the goblin beside it shaking it awake,
// damage waking it, and the spell's minute running out.

private val THE_TURN_PASSES: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

private val WAKING: Occurrence<DndEvent> = Occurrence.Own(DndEvent.EffectEnded(GOBLIN, SLEEPING, ActorId.PLAYER))

/** The goblin on 5,1 with [sleep] on it, the other goblin on [other], on [whose] turn in [round]. */
private fun aSleepingGoblin(
    sleep: ActiveEffect = putToSleep(),
    other: Square = Square(6, 1),
    whose: ActorId = GOBLIN,
    round: Int = 1,
): DndState = theWizardFacingTheSleepyGoblins(goblin = aGoblin(effects = listOf(sleep)), other = aGoblin(GOBLIN_2) to other)
    .atTurnOf(whose, round)

/** The same fight with the wizard dead, at 0 Hit Points with three failed Death Saving Throws, so its turns pass it by. */
private fun DndState.withADeadWizard(): DndState = DndState(
    actors.values.map { if (it.id == ActorId.PLAYER) it.copy(hp = 0, deathSaves = Actor.DeathSaves(0, 3)) else it },
    gold, difficulty, combat,
)

/** The same fight with the goblin knocked Prone before it fell asleep, so Sleep comes last among what is on it. */
private fun DndState.withTheGoblinProneFirst(): DndState = DndState(
    actors.values.map { if (it.id == GOBLIN) it.copy(effects = listOf(given(Condition.Prone, ActorId.PLAYER)) + it.effects) else it },
    gold, difficulty, combat,
)

class SleepingTest {
    @Test
    fun `a sleeping goblin failing its save again at the end of its turn falls unconscious`() {
        // Given
        val fight = aSleepingGoblin()
        val expected = listOf(aGoblinSavingAgainstSleep(GOBLIN, 4, 3), WAKING) +
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, sleepingSoundly())) + THE_TURN_PASSES

        // When
        val actual = fight.played(DndFrame.EndTurn, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleeping goblin saving at the end of its turn wakes`() {
        // Given
        val fight = aSleepingGoblin()
        val expected = listOf(aGoblinSavingAgainstSleep(GOBLIN, 14, 13), WAKING, THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn, 14).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleeping goblin one short of the dc falls unconscious`() {
        // Given
        val fight = aSleepingGoblin()
        val expected = listOf(aGoblinSavingAgainstSleep(GOBLIN, 13, 12), WAKING) +
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, sleepingSoundly())) + THE_TURN_PASSES

        // When
        val actual = fight.played(DndFrame.EndTurn, 13).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious goblin makes no more saves`() {
        // Given
        val fight = aSleepingGoblin(sleep = sleepingSoundly())
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin beside a sleeping one may shake it out of it`() {
        // Given
        val fight = aSleepingGoblin(whose = GOBLIN_2)
        val expected = listOf(Option(Option.Id("tactic:shake|goblin"), "Shake goblin out of it"))

        // When
        val actual = checkNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith("tactic:shake") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 10 feet from the sleeping one may not shake it`() {
        // Given
        val fight = aSleepingGoblin(other = Square(7, 1), whose = GOBLIN_2)
        val expected = emptyList<Option>()

        // When
        val actual = checkNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith("tactic:shake") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside an awake one has nothing to shake it out of`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins().atTurnOf(GOBLIN_2)
        val expected = emptyList<Option>()

        // When
        val actual = checkNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith("tactic:shake") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shaking ends only the sleep, not what else holds the goblin`() {
        // Given
        val prone = given(Condition.Prone, ActorId.PLAYER)
        val fight = theWizardFacingTheSleepyGoblins(goblin = aGoblin(effects = listOf(putToSleep(), prone))).atTurnOf(GOBLIN_2)
        val expected = listOf(prone)

        // When
        val actual = fight.played(DndFrame.TakeAction(GOBLIN_2, TurnChoice.Shake(GOBLIN))).state.actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin prone and then put to sleep may still be shaken out of it`() {
        // Given
        val fight = aSleepingGoblin(whose = GOBLIN_2).withTheGoblinProneFirst()
        val expected = listOf(Option(Option.Id("tactic:shake|goblin"), "Shake goblin out of it"))

        // When
        val actual = checkNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith("tactic:shake") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shaking a goblin prone and then put to sleep leaves it prone`() {
        // Given
        val fight = aSleepingGoblin(whose = GOBLIN_2).withTheGoblinProneFirst()
        val expected = listOf(given(Condition.Prone, ActorId.PLAYER))

        // When
        val actual = fight.played(DndFrame.TakeAction(GOBLIN_2, TurnChoice.Shake(GOBLIN))).state.actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin prone and then put to sleep saves once at the end of its turn`() {
        // Given
        val fight = aSleepingGoblin().withTheGoblinProneFirst()
        val expected = listOf(aGoblinSavingAgainstSleep(GOBLIN, 4, 3), WAKING) +
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, sleepingSoundly())) + THE_TURN_PASSES

        // When
        val actual = fight.played(DndFrame.EndTurn, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shaking a sleeping goblin spends the action and wakes it`() {
        // Given
        val fight = aSleepingGoblin(whose = GOBLIN_2)
        val expected = listOf(Occurrence.Own(DndEvent.BudgetSpent(GOBLIN_2, Actor.Budget.Part.Action)), WAKING)

        // When
        val actual = fight.played(DndFrame.TakeAction(GOBLIN_2, TurnChoice.Shake(GOBLIN))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin beside the sleeping one shoots the wizard rather than shake it`() {
        // Given
        val fight = aSleepingGoblin(whose = GOBLIN_2)
        val expected = Option.Id("monster:1|player")

        // When
        val actual = ARENA_RULES.decidePolicy(checkNotNull(ARENA_RULES.nextDecision(fight)), fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a single point of damage wakes a sleeping goblin`() {
        // Given
        val fight = aSleepingGoblin()
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.Damaged(GOBLIN, 1, false, false)).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep runs out as the wizards turn starts in the eleventh round`() {
        // Given
        val fight = aSleepingGoblin(whose = GOBLIN_2, round = 10)
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.TurnAdvanced).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep still holds as the wizards turn starts in the tenth round`() {
        // Given
        val fight = aSleepingGoblin(whose = GOBLIN_2, round = 9)
        val expected = listOf(putToSleep())

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.TurnAdvanced).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the wizard dead, sleep holds through the eleventh round its turn is passed over in`() {
        // Given
        val fight = aSleepingGoblin(whose = GOBLIN_2, round = 10).withADeadWizard()
        val expected = listOf(putToSleep())

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.TurnAdvanced).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the wizard dead, sleep runs out as the twelfth round starts`() {
        // Given
        val fight = aSleepingGoblin(whose = GOBLIN_2, round = 11).withADeadWizard()
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.TurnAdvanced).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizards concentration ending wakes even an unconscious goblin`() {
        // Given
        val fight = aSleepingGoblin(sleep = sleepingSoundly())
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.ConcentrationEnded(ActorId.PLAYER))
            .actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }
}
