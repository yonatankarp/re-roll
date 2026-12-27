package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Suffocating underwater: once a creature that breathes only air has no breath left to hold, it gains a level of
// Exhaustion at the end of each of its turns, marked as suffocation's, and the party loses those levels as the fight
// ends. A fighter of Constitution 10 on 5,5, its turn, and a goblin that breathes water on 5,6.

private val PLAYER = ActorId.PLAYER

private fun theFighterAs(fighter: Actor, round: Int = 1) =
    anUnderwaterArena(fighter to Square(5, 5), aGoblinMadeUp(GILLED_GOBLIN) to Square(5, 6), round = round)

private fun outOfBreath(exhaustion: Int = 0) = thePlayerAs(aFighterOfConstitution(10), exhaustion = exhaustion)

private fun DndState.turnEnding() = WATER_RULES.runFrame(DndFrame.EndTurn, this, noDice())

private fun DndState.exhaustionAsTheTurnEnds(): List<DndEvent> =
    turnEnding().events.mapNotNull { (it as? Occurrence.Own)?.event }.filter { it is DndEvent.ExhaustionChanged || it is DndEvent.EffectAdded }

class SuffocationTest {
    @Test
    fun `out of breath underwater the fighter suffocates as its turn ends`() {
        // Given
        val fight = theFighterAs(outOfBreath())
        val expected = listOf(
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, suffocatedOnce(PLAYER))),
            Occurrence.Own(DndEvent.ExhaustionChanged(PLAYER, 1)),
        )

        // When
        val actual = fight.turnEnding().events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight is looked at after the fighter suffocates, then its turn ends`() {
        // Given
        val fight = theFighterAs(outOfBreath())
        val expected = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.FinishTurn))

        // When
        val actual = fight.turnEnding().next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of breath at the fifth level of exhaustion the fighter suffocates to death`() {
        // Given
        val fight = theFighterAs(outOfBreath(exhaustion = 5))
        val expected = listOf(
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, suffocatedOnce(PLAYER))),
            Occurrence.Own(DndEvent.ExhaustionChanged(PLAYER, 1)),
            Occurrence.Own(DndEvent.ExhaustedToDeath(PLAYER)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(PLAYER)),
        )

        // When
        val actual = fight.turnEnding().events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `holding its breath underwater the fighter does not suffocate`() {
        // Given
        val fight = theFighterAs(thePlayerAs(aFighterOfConstitution(10), effects = listOf(breathUntil(PLAYER, 11))))
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.exhaustionAsTheTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with gills never suffocates underwater`() {
        // Given
        val fight = theFighterAs(thePlayerAs(A_GILLED_FIGHTER))
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.exhaustionAsTheTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of the water a fighter with no breath held does not suffocate`() {
        // Given
        val fight = anArena(outOfBreath() to Square(5, 5), aGoblinMadeUp(GILLED_GOBLIN) to Square(5, 6))
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.exhaustionAsTheTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to exhaustion never suffocates underwater`() {
        // Given
        val fight = anUnderwaterArena(outOfBreath() to Square(5, 5), aGoblinMadeUp(TIRELESS_GOBLIN) to Square(5, 6), index = 1)
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.exhaustionAsTheTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead fighter does not suffocate`() {
        // Given
        val dead = thePlayerAs(aFighterOfConstitution(10)).copy(hp = 0, deathSaves = Actor.DeathSaves(0, 3))
        val fight = theFighterAs(dead)
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.suffocating(dead, WATER_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter of constitution 10 holds its breath through round 10 and suffocates as its turn in round 11 ends`() {
        // Given
        val fighter = thePlayerAs(aFighterOfConstitution(10), effects = listOf(breathUntil(PLAYER, 11)))
        val fight = theFighterAs(fighter, round = 10)
        val expected = listOf(emptyList(), emptyList(), listOf(DndEvent.ExhaustionChanged(PLAYER, 1)))

        // When
        val fighterInRound10 = fight.exhaustionAsTheTurnEnds().filterIsInstance<DndEvent.ExhaustionChanged>()
        val goblinsTurn = fight.after(fight.turnEnding().events)
        val goblinInRound10 = goblinsTurn.exhaustionAsTheTurnEnds().filterIsInstance<DndEvent.ExhaustionChanged>()
        val fightersTurn = goblinsTurn.after(goblinsTurn.turnEnding().events)
        val fighterInRound11 = fightersTurn.exhaustionAsTheTurnEnds().filterIsInstance<DndEvent.ExhaustionChanged>()
        val actual = listOf(fighterInRound10, goblinInRound10, fighterInRound11)

        // Then
        assertEquals(expected, actual)
    }
}
