package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a fight is over, asked after a Death Saving Throw (and, later, after every blow): one side beaten, or the
// player's character dead.

private val PLAYER = ActorId.PLAYER
private val FIRST_GOBLIN = ActorId("goblin-1")
private val SECOND_GOBLIN = ActorId("goblin-2")
private val DEFEAT_CONTINUES = Encounter.Options(canFlee = false, standOffWins = false, defeatContinues = true)

private fun ended(outcome: Encounter.Outcome): List<Occurrence<DndEvent>> =
    listOf(Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, outcome)), Occurrence.Own(DndEvent.CombatEnded))

private val PARTY_DEFEATED = listOf(Occurrence.Told(NarrativeEvent.PartyDefeated))

private val NOT_OVER = emptyList<Occurrence<DndEvent>>()

private fun checked(fight: DndState) = THE_RULES.runFrame(DndFrame.CheckCombatEnd, fight, noDice()).events

class FightEndTest {
    @Test
    fun `with every foe down the party wins and finds the loot, its gear put in the pack`() {
        // Given
        val items =
            listOf("potion-of-healing", "ring-of-protection", "scale-mail", "longsword", "shield").map(::srdItem)
        val gear = listOf("scale-mail", "longsword", "shield").map(::srdItem)
        val fight = aFight(
            fighter(PLAYER), goblin(FIRST_GOBLIN, hp = 0), goblin(SECOND_GOBLIN, hp = 0),
            loot = DndEncounter.Loot(Coins.of(3000), items),
        )
        val expected =
            ended(Encounter.Outcome.Victory) +
                Occurrence.Own(DndEvent.TreasureFound(PLAYER, Coins.of(3000), items, gear))

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every foe down and no loot the party wins`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(hp = 0))
        val expected = ended(Encounter.Outcome.Victory)

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party wins with the player down while an ally stands`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0), fighter(ALLY), goblin(hp = 0))
        val expected = ended(Encounter.Outcome.Victory)

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe still standing keeps the fight going`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(FIRST_GOBLIN, hp = 0), goblin(SECOND_GOBLIN))
        val expected = NOT_OVER

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player down with an ally standing keeps the fight going`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0), fighter(ALLY), goblin())
        val expected = NOT_OVER

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player dead defeats the party even with an ally standing and a defeat to carry on from`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0, failures = 3), fighter(ALLY), goblin(), options = DEFEAT_CONTINUES)
        val expected = PARTY_DEFEATED

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player dead defeats the party even with every foe down`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0, failures = 3), goblin(hp = 0), options = DEFEAT_CONTINUES)
        val expected = PARTY_DEFEATED

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the whole party down with the player dying loses the fight where the story carries on`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0), fighter(ALLY, hp = 0), goblin(), options = DEFEAT_CONTINUES)
        val expected = ended(Encounter.Outcome.Defeat)

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the whole party down with the player stable loses the fight where the story carries on`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0, successes = 3), goblin(), options = DEFEAT_CONTINUES)
        val expected = ended(Encounter.Outcome.Defeat)

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the whole party down defeats the party where the story does not carry on`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0), fighter(ALLY, hp = 0), goblin())
        val expected = PARTY_DEFEATED

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of a fight nothing is over`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected = NOT_OVER

        // When
        val actual = checked(fighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the whole party down with every foe down too is still a win`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0), goblin(hp = 0))
        val expected = ended(Encounter.Outcome.Victory)

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }
}
