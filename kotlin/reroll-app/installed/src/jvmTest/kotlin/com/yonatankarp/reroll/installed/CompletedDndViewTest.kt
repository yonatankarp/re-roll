package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// What D&D's view shows beside its own: a clue found, and what a run's ending counts, the foes the party defeated and
// the levels the hero gained, in words.
class CompletedDndViewTest {
    private val completed = CompletedDndView(ShowsNoWords)

    @Test
    fun `four foes defeated and one level gained are counted as the ending tells them`() {
        // Given
        val said = saidOnTheRoad(
            NarrativeEvent.ActorDefeated(GOBLIN_1), NarrativeEvent.ActorDefeated(GOBLIN_2),
            NarrativeEvent.ActorDefeated(GOBLIN_1), NarrativeEvent.ActorDefeated(GOBLIN_2),
            NarrativeEvent.LevelGained(ActorId.PLAYER),
        )
        val expected = listOf("4 foes defeated", "1 level gained")

        // When
        val actual = completed.tally(said)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one foe defeated and two levels gained are told as one and as more`() {
        // Given
        val said = saidOnTheRoad(
            NarrativeEvent.LevelGained(ActorId.PLAYER), NarrativeEvent.ActorDefeated(GOBLIN_1), NarrativeEvent.LevelGained(ActorId.PLAYER),
        )
        val expected = listOf("1 foe defeated", "2 levels gained")

        // When
        val actual = completed.tally(said)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `levels gained alone are counted with no foes before them`() {
        // Given
        val said = saidOnTheRoad(NarrativeEvent.LevelGained(ActorId.PLAYER))
        val expected = listOf("1 level gained")

        // When
        val actual = completed.tally(said)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member of the party who falls is no foe defeated`() {
        // Given
        val said = saidOnTheRoad(NarrativeEvent.ActorDefeated(COMPANION), NarrativeEvent.ActorDefeated(ActorId.PLAYER))
        val expected = emptyList<String>()

        // When
        val actual = completed.tally(said)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature the run no longer holds counts as a foe defeated`() {
        // Given
        val said = saidOnTheRoad(NarrativeEvent.ActorDefeated(ActorId("camp:goblin-boss")))
        val expected = listOf("1 foe defeated")

        // When
        val actual = completed.tally(said)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companions level is not the heros`() {
        // Given
        val said = saidOnTheRoad(NarrativeEvent.LevelGained(COMPANION))
        val expected = emptyList<String>()

        // When
        val actual = completed.tally(said)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party that falls in a fight counts nothing`() {
        // Given
        val roadside = Encounter.Id("roadside")
        val said = saidOnTheRoad(
            NarrativeEvent.EncounterStarted(roadside), NarrativeEvent.ActorDowned(COMPANION), NarrativeEvent.ActorDowned(ActorId.PLAYER),
            NarrativeEvent.GmOpportunity, NarrativeEvent.PartyDefeated, NarrativeEvent.EncounterEnded(roadside, Encounter.Outcome.Defeat),
        )
        val expected = emptyList<String>()

        // When
        val actual = completed.tally(said)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clue found is told as it reads`() {
        // Given
        val expected = "Fresh mortar dust on the caretaker's sleeves."

        // When
        val actual = completed.clue("Fresh mortar dust on the caretaker's sleeves.")

        // Then
        assertEquals(expected, actual)
    }
}
