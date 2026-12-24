package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin laughing under the wizard's Hideous Laughter: one save for its fit at the end of its turn, another with
// Advantage when damage hurts it, a success ending both its conditions, and the wizard's Concentration holding them.

private val THE_TURN_PASSES: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

/** The dagger's 1d4 rolled 3, with the wizard's Dexterity, as the goblin takes it. */
private val STABBED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.Damaged(GOBLIN, 5, false, false, DamageType.Piercing))

class LaughingTest {
    @Test
    fun `a laughing goblin failing its save at the end of its turn makes one save for both conditions and keeps laughing`() {
        // Given
        val fight = theWizardFacingAGoblin(goblin = aLaughingGoblin(), whose = GOBLIN)
        val expected = listOf(theGoblinSavingAgainstLaughter(5, 4), THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn, 5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a laughing goblin saving at the end of its turn stops laughing`() {
        // Given
        val fight = theWizardFacingAGoblin(goblin = aLaughingGoblin(), whose = GOBLIN)
        val expected = listOf(theGoblinSavingAgainstLaughter(15, 14), THE_FIT_ENDING, THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin asleep and then laughing saves against each spell in the order they came`() {
        // Given
        val goblin = aGoblin(effects = listOf(putToSleep()) + LAUGHING_FIT)
        val fight = theWizardFacingAGoblin(goblin = goblin, whose = GOBLIN)
        val expected = listOf(
            aGoblinSavingAgainstSleep(GOBLIN, 5, 4), Occurrence.Own(DndEvent.EffectEnded(GOBLIN, SLEEPING, ActorId.PLAYER)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, sleepingSoundly())),
            theGoblinSavingAgainstLaughter(15, 14), THE_FIT_ENDING, THE_TURN_PASSES,
        )

        // When
        val actual = fight.played(DndFrame.EndTurn, 5, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger hurting a laughing goblin gives it a save with advantage that ends its fit`() {
        // Given
        val fight = theWizardFacingAGoblin(goblin = aLaughingGoblin())
        val expected = listOf(STABBED, theGoblinSavingAgainstLaughter(15, 14, setAside = 5), THE_FIT_ENDING)

        // When
        val actual = fight.played(THE_DAGGER_HITS_THE_GOBLIN, 3, 5, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save on damage keeps the higher die when it comes first`() {
        // Given
        val fight = theWizardFacingAGoblin(goblin = aLaughingGoblin())
        val expected = listOf(STABBED, theGoblinSavingAgainstLaughter(15, 14, setAside = 5), THE_FIT_ENDING)

        // When
        val actual = fight.played(THE_DAGGER_HITS_THE_GOBLIN, 3, 15, 5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin failing its save on damage keeps laughing`() {
        // Given
        val fight = theWizardFacingAGoblin(goblin = aLaughingGoblin())
        val expected = listOf(STABBED, theGoblinSavingAgainstLaughter(8, 7, setAside = 5))

        // When
        val actual = fight.played(THE_DAGGER_HITS_THE_GOBLIN, 3, 5, 8).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the dagger kills makes no save`() {
        // Given
        val fight = theWizardFacingAGoblin(goblin = aLaughingGoblin(hp = 2))
        val expected = listOf(STABBED, Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN)))

        // When
        val actual = fight.played(THE_DAGGER_HITS_THE_GOBLIN, 3, 5, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger hurting a goblin laughing at nothing gives it no save`() {
        // Given
        val fight = theWizardFacingAGoblin(goblin = aGoblin(effects = listOf(given(Condition.Prone, ActorId.PLAYER))))
        val expected = listOf(STABBED)

        // When
        val actual = fight.played(THE_DAGGER_HITS_THE_GOBLIN, 3, 5, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a longsword hit a goblin is immune to gives it no save`() {
        // Given
        val goblin = aGoblin(statBlock = testMonster("slash-immune"), effects = LAUGHING_FIT)
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), goblin to Square(5, 4))
        val hit = DndFrame.ApplyHit(ActorId.PLAYER, LONGSWORD, GOBLIN, critical = false, edge = Edge.None, slot = null)
        val expected = emptyList<DndEvent.RollReported>()

        // When
        val actual = fight.played(hit, 5, 3, 15, 15).events
            .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.RollReported>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizards concentration ending ends the fit`() {
        // Given
        val fight = theWizardFacingAGoblin(goblin = aLaughingGoblin())
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.ConcentrationEnded(ActorId.PLAYER)).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }
}
